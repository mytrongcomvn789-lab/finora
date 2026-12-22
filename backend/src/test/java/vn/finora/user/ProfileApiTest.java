package vn.finora.user;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import vn.finora.support.Browser;
import vn.finora.support.IntegrationTest;
import vn.finora.user.service.UserService;

@IntegrationTest
class ProfileApiTest {

    private static final String NEW_PASSWORD = "mật-khẩu-mới";

    @Autowired
    private MockMvc mvc;

    @Autowired
    private JdbcTemplate jdbc;

    @Autowired
    private UserService userService;

    private final String email = Browser.newEmail();
    private Browser browser;

    @BeforeEach
    void register() throws Exception {
        browser = new Browser(mvc);
        browser.register(email).andExpect(status().isCreated());
    }

    private ResultActions changePassword(String current, String password, String confirm) throws Exception {
        return browser.put("/api/v1/users/me/password", """
                {"currentPassword": "%s", "newPassword": "%s", "confirmPassword": "%s"}""".formatted(current, password, confirm));
    }

    @Test
    void renameChangesOnlyTheCurrentUser() throws Exception {
        Browser other = Browser.registered(mvc);
        browser.put("/api/v1/users/me", "{\"fullName\": \"  Trần Thị Bình \", \"id\": 1, \"email\": \"khac@example.com\"}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.fullName").value("Trần Thị Bình"))
                .andExpect(jsonPath("$.initials").value("TB"))
                .andExpect(jsonPath("$.email").value(email));
        browser.get("/api/v1/auth/me").andExpect(jsonPath("$.fullName").value("Trần Thị Bình"));
        other.get("/api/v1/auth/me").andExpect(jsonPath("$.fullName").value("Nguyễn Văn An"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"{}", "{\"fullName\": \"   \"}", "{\"fullName\": \"a\\u0000b\"}"})
    void invalidNameIsRejected(String json) throws Exception {
        browser.put("/api/v1/users/me", json).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.length()").value(1)).andExpect(jsonPath("$.errors[0].field").value("fullName"));
    }

    @Test
    void nameIsLimitedTo100Characters() throws Exception {
        browser.put("/api/v1/users/me", "{\"fullName\": \"%s\"}".formatted("ậ".repeat(100))).andExpect(status().isOk());
        browser.put("/api/v1/users/me", "{\"fullName\": \"%s\"}".formatted("a".repeat(101))).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors[0].code").value("SIZE"));
    }

    @Test
    void changingPasswordKeepsThisSessionAndEndsTheOthers() throws Exception {
        Browser phone = new Browser(mvc);
        phone.login(email, Browser.PASSWORD).andExpect(status().isOk());
        Browser stranger = Browser.registered(mvc);

        changePassword(Browser.PASSWORD, NEW_PASSWORD, NEW_PASSWORD).andExpect(status().isNoContent());

        browser.get("/api/v1/auth/me").andExpect(status().isOk());
        phone.get("/api/v1/auth/me").andExpect(status().isUnauthorized());
        stranger.get("/api/v1/auth/me").andExpect(status().isOk());
        new Browser(mvc).login(email, Browser.PASSWORD).andExpect(status().isUnauthorized());
        new Browser(mvc).login(email, NEW_PASSWORD).andExpect(status().isOk());
    }

    @Test
    void wrongCurrentPasswordChangesNothing() throws Exception {
        Browser phone = new Browser(mvc);
        phone.login(email, Browser.PASSWORD);
        changePassword("sai-mat-khau", NEW_PASSWORD, NEW_PASSWORD).andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.code").value("CURRENT_PASSWORD_INCORRECT"));
        phone.get("/api/v1/auth/me").andExpect(status().isOk());
        new Browser(mvc).login(email, Browser.PASSWORD).andExpect(status().isOk());
    }

    @ParameterizedTest
    @CsvSource({
            "'', matkhau456, matkhau456, currentPassword",
            "matkhau123, ngan, ngan, newPassword",
            "matkhau123, matkhau123, matkhau123, newPassword",
            "matkhau123, matkhau456, matkhau457, confirmPassword"})
    void invalidFormNamesTheField(String current, String password, String confirm, String field) throws Exception {
        changePassword(current, password, confirm).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.length()").value(1)).andExpect(jsonPath("$.errors[0].field").value(field));
    }

    @Test
    void guessingTheCurrentPasswordIsLimited() throws Exception {
        for (int i = 0; i < 10; i++) {
            changePassword("doan-lan-" + i, NEW_PASSWORD, NEW_PASSWORD).andExpect(status().isUnprocessableContent());
        }
        changePassword(Browser.PASSWORD, NEW_PASSWORD, NEW_PASSWORD).andExpect(status().isTooManyRequests());
    }

    /** Mật khẩu bị đổi ở nơi khác giữa lúc đối chiếu và lúc lưu thì không được ghi đè. */
    @Test
    void passwordChangedElsewhereMeanwhileIsNotOverwritten() {
        Long id = jdbc.queryForObject("SELECT id FROM users WHERE email = ?", Long.class, email);
        String hash = jdbc.queryForObject("SELECT password_hash FROM users WHERE id = ?", String.class, id);
        assertThat(userService.changePassword(id, "hash-cu", "hash-moi", "phien")).isFalse();
        assertThat(jdbc.queryForObject("SELECT password_hash FROM users WHERE id = ?", String.class, id)).isEqualTo(hash);
    }

    @Test
    void loginIsRequired() throws Exception {
        Browser anonymous = new Browser(mvc);
        anonymous.put("/api/v1/users/me", "{\"fullName\": \"A\"}").andExpect(status().isUnauthorized());
        anonymous.put("/api/v1/users/me/password", "{}").andExpect(status().isUnauthorized());
        anonymous.get("/api/v1/settings").andExpect(status().isUnauthorized());
    }
}
