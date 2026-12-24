package vn.finora.auth;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.endsWith;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import vn.finora.support.Browser;
import vn.finora.support.IntegrationTest;

@IntegrationTest
class AuthApiTest {

    @Autowired
    private MockMvc mvc;

    @Autowired
    private JdbcTemplate jdbc;

    private ResultActions register(String fullName, String email, String password, String confirm) throws Exception {
        return new Browser(mvc).post("/api/v1/auth/register", """
                {"fullName": "%s", "email": "%s", "password": "%s", "confirmPassword": "%s"}""".formatted(fullName, email, password, confirm));
    }

    /** T-AUTH-1. */
    @Test
    void registerCreatesAccountWithDefaultsAndLogsIn() throws Exception {
        String email = Browser.newEmail();
        Browser browser = new Browser(mvc);
        String body = browser.register("  " + email.toUpperCase() + " ")
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.email").value(email))
                .andExpect(jsonPath("$.fullName").value("Nguyễn Văn An"))
                .andExpect(jsonPath("$.initials").value("NA"))
                .andExpect(jsonPath("$.avatarUrl").isEmpty())
                .andExpect(jsonPath("$.createdAt", endsWith("+07:00")))
                .andReturn().getResponse().getContentAsString();
        assertThat(body).doesNotContainIgnoringCase("password");
        browser.get("/api/v1/auth/me").andExpect(status().isOk()).andExpect(jsonPath("$.email").value(email));

        long id = JsonPath.<Integer>read(body, "$.id");
        assertThat(jdbc.queryForObject("SELECT password_hash FROM users WHERE id = ?", String.class, id)).startsWith("$2a$12$");
        assertThat(jdbc.queryForMap("SELECT * FROM user_preferences WHERE user_id = ?", id))
                .containsEntry("theme", "SYSTEM").containsEntry("date_format", "DD_MM_YYYY")
                .containsEntry("number_format", "DOT_GROUPING").containsEntry("default_wallet_id", null);
        assertThat(jdbc.queryForObject("""
                SELECT notification_settings = '{"BUDGET":true,"GOAL":true,"RECURRING":true}'::jsonb
                FROM user_preferences WHERE user_id = ?""", Boolean.class, id)).isTrue();
        assertThat(jdbc.queryForList("""
                SELECT type || ':' || count(*) || ':' || string_agg(system_key, ',') FROM categories
                WHERE user_id = ? AND is_default AND status = 'ACTIVE' GROUP BY type ORDER BY type""", String.class, id))
                .containsExactly("EXPENSE:10:OTHER_EXPENSE", "INCOME:7:OTHER_INCOME");
    }

    /** T-AUTH-2. */
    @Test
    void emailIsUniqueIgnoringCase() throws Exception {
        String email = Browser.newEmail();
        new Browser(mvc).register(email).andExpect(status().isCreated());
        Browser second = new Browser(mvc);
        second.register(email.toUpperCase()).andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("EMAIL_ALREADY_USED"));
        assertThat(second.cookie("FINORA_SESSION")).isNull();
    }

    @Test
    void concurrentRegistrationsWithSameEmailCreateOneAccount() throws Exception {
        String email = Browser.newEmail();
        CyclicBarrier start = new CyclicBarrier(2);
        Callable<Integer> attempt = () -> {
            Browser browser = new Browser(mvc);
            start.await();
            return browser.register(email).andReturn().getResponse().getStatus();
        };
        try (ExecutorService executor = Executors.newFixedThreadPool(2)) {
            var first = executor.submit(attempt);
            var second = executor.submit(attempt);
            assertThat(List.of(first.get(), second.get())).containsExactlyInAnyOrder(201, 409);
        }
        assertThat(jdbc.queryForObject("""
                SELECT count(*) FROM categories c JOIN users u ON u.id = c.user_id WHERE u.email = ?""", Integer.class, email)).isEqualTo(17);
    }

    /** T-AUTH-8. */
    @ParameterizedTest
    @CsvSource(nullValues = "null", value = {
            "'   ', a@example.com, matkhau123, matkhau123, fullName, NOT_BLANK",
            "An, khong-phai-email, matkhau123, matkhau123, email, EMAIL_ADDRESS",
            "An, a@b, matkhau123, matkhau123, email, EMAIL_ADDRESS",
            "An, á@example.com, matkhau123, matkhau123, email, EMAIL_ADDRESS",
            "An\\u0000, a@example.com, matkhau123, matkhau123, fullName, PATTERN",
            "An, a@example.com, 1234567, 1234567, password, NEW_PASSWORD",
            // 25 ký tự nhưng 75 byte
            "An, a@example.com, ậậậậậậậậậậậậậậậậậậậậậậậậậ, ậậậậậậậậậậậậậậậậậậậậậậậậậ, password, NEW_PASSWORD",
            "An, a@example.com, matkhau123, matkhau124, confirmPassword, PASSWORD_CONFIRMATION_MISMATCH"})
    void invalidRegistrationNamesTheField(String fullName, String email, String password, String confirm, String field, String code)
            throws Exception {
        register(fullName, email, password, confirm)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_FAILED"))
                .andExpect(jsonPath("$.errors.length()").value(1))
                .andExpect(jsonPath("$.errors[0].field").value(field))
                .andExpect(jsonPath("$.errors[0].code").value(code));
    }

    @Test
    void longestAllowedPasswordWorks() throws Exception {
        String email = Browser.newEmail();
        String password = "ậ".repeat(24); // đúng 72 byte
        register("An", email, password, password).andExpect(status().isCreated());
        new Browser(mvc).login(email, password).andExpect(status().isOk());
        new Browser(mvc).login(email, password + "x").andExpect(status().isUnauthorized());
    }

    /** T-AUTH-3. */
    @Test
    void wrongPasswordAndUnknownEmailLookTheSame() throws Exception {
        String email = Browser.newEmail();
        new Browser(mvc).register(email);
        Browser browser = new Browser(mvc);
        String[] bodies = new String[2];
        String[] emails = {email, Browser.newEmail()};
        for (int i = 0; i < 2; i++) {
            bodies[i] = browser.login(emails[i], "sai-mat-khau").andExpect(status().isUnauthorized())
                    .andExpect(jsonPath("$.code").value("INVALID_CREDENTIALS"))
                    .andReturn().getResponse().getContentAsString().replaceAll("\"traceId\":\"[^\"]*\"", "");
        }
        assertThat(bodies[0]).isEqualTo(bodies[1]);
        assertThat(browser.cookie("FINORA_SESSION")).isNull();
        browser.login(" " + email.toUpperCase(), Browser.PASSWORD).andExpect(status().isOk()).andExpect(jsonPath("$.email").value(email));
    }

    @Test
    void sessionOfDeletedUserIsRejected() throws Exception {
        String email = Browser.newEmail();
        Browser browser = new Browser(mvc);
        browser.register(email);
        jdbc.update("DELETE FROM users WHERE email = ?", email);
        browser.get("/api/v1/auth/me").andExpect(status().isUnauthorized()).andExpect(jsonPath("$.code").value("UNAUTHENTICATED"));
    }

    @Test
    void eachBrowserSeesOnlyItsOwnUser() throws Exception {
        String first = Browser.newEmail();
        String second = Browser.newEmail();
        Browser a = new Browser(mvc);
        Browser b = new Browser(mvc);
        a.register(first);
        b.register(second);
        a.get("/api/v1/auth/me").andExpect(jsonPath("$.email").value(first));
        b.get("/api/v1/auth/me").andExpect(jsonPath("$.email").value(second));
        a.get("/api/v1/auth/me?userId=1").andExpect(jsonPath("$.email").value(first));
        a.get("/api/v1/auth/me").andExpect(content().string(org.hamcrest.Matchers.not(org.hamcrest.Matchers.containsString(second))));
    }
}
