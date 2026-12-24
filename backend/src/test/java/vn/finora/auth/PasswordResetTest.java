package vn.finora.auth;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import jakarta.mail.BodyPart;
import jakarta.mail.Multipart;
import jakarta.mail.Part;
import jakarta.mail.internet.MimeMessage;
import java.time.Duration;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import vn.finora.auth.service.PasswordResetTokenCleanupJob;
import vn.finora.support.Browser;
import vn.finora.support.FakeMailSender;
import vn.finora.support.IntegrationTest;
import vn.finora.support.MutableClock;
import vn.finora.support.TestClock;

@IntegrationTest
@ExtendWith(OutputCaptureExtension.class)
class PasswordResetTest {

    private static final String NEW_PASSWORD = "mật-khẩu-mới";
    private static final long MAIL_TIMEOUT = 10_000;
    private static final Pattern LINK = Pattern.compile("https://finora\\.test/reset-password\\?token=([A-Za-z0-9_-]{43})(?![A-Za-z0-9_-])");

    @Autowired
    private MockMvc mvc;

    @Autowired
    private JdbcTemplate jdbc;

    @Autowired
    private FakeMailSender mail;

    @Autowired
    private MutableClock clock;

    @Autowired
    private PasswordResetTokenCleanupJob cleanup;

    @AfterEach
    void restore() {
        clock.set(TestClock.START);
        mail.setFailing(false);
    }

    private static ResultActions forgot(Browser browser, String email) throws Exception {
        return browser.post("/api/v1/auth/forgot-password", "{\"email\": \"%s\"}".formatted(email));
    }

    private static ResultActions reset(Browser browser, String token, String password) throws Exception {
        return browser.post("/api/v1/auth/reset-password", """
                {"token": "%s", "newPassword": "%s", "confirmPassword": "%s"}""".formatted(token, password, password));
    }

    private String requestToken(String email) throws Exception {
        forgot(new Browser(mvc), email).andExpect(status().isAccepted());
        MimeMessage message = mail.next(email, MAIL_TIMEOUT);
        assertThat(message).as("email đặt lại mật khẩu").isNotNull();
        return tokenIn(text(message, "text/plain"));
    }

    private static String tokenIn(String body) {
        Matcher matcher = LINK.matcher(body);
        assertThat(matcher.find()).as(body).isTrue();
        return matcher.group(1);
    }

    private static String text(Part part, String type) throws Exception {
        if (part.isMimeType(type)) {
            return (String) part.getContent();
        }
        if (part.getContent() instanceof Multipart parts) {
            for (int i = 0; i < parts.getCount(); i++) {
                BodyPart child = parts.getBodyPart(i);
                String found = text(child, type);
                if (found != null) {
                    return found;
                }
            }
        }
        return null;
    }

    /** T-AUTH-6. */
    @Test
    void linkInTheEmailChangesThePasswordAndEndsEverySession() throws Exception {
        String email = Browser.newEmail();
        Browser laptop = new Browser(mvc);
        laptop.register(email);
        Browser phone = new Browser(mvc);
        phone.login(email, Browser.PASSWORD).andExpect(status().isOk());
        Browser stranger = Browser.registered(mvc);

        forgot(new Browser(mvc), " " + email.toUpperCase()).andExpect(status().isAccepted()).andExpect(content().string(""));
        MimeMessage message = mail.next(email, MAIL_TIMEOUT);
        assertThat(message.getSubject()).isEqualTo("Đặt lại mật khẩu Finora");
        assertThat(message.getFrom()[0]).hasToString("Finora <no-reply@finora.test>");
        String token = tokenIn(text(message, "text/plain"));
        assertThat(tokenIn(text(message, "text/html"))).isEqualTo(token);
        assertThat(text(message, "text/html")).contains("30</span> phút").doesNotContain("Nguyễn Văn An");
        assertThat(jdbc.queryForObject("SELECT count(*) FROM password_reset_tokens WHERE token_hash = ?", Integer.class, token)).isZero();

        Browser browser = new Browser(mvc);
        reset(browser, token, NEW_PASSWORD).andExpect(status().isNoContent());
        assertThat(browser.cookie("FINORA_SESSION")).isNull();
        laptop.get("/api/v1/auth/me").andExpect(status().isUnauthorized());
        phone.get("/api/v1/auth/me").andExpect(status().isUnauthorized());
        stranger.get("/api/v1/auth/me").andExpect(status().isOk());
        new Browser(mvc).login(email, Browser.PASSWORD).andExpect(status().isUnauthorized());
        new Browser(mvc).login(email, NEW_PASSWORD).andExpect(status().isOk());
        reset(browser, token, "lan-thu-hai").andExpect(status().isBadRequest()).andExpect(jsonPath("$.code").value("INVALID_RESET_TOKEN"));
    }

    @Test
    void resettingWhileLoggedInEndsThatSessionToo() throws Exception {
        String email = Browser.newEmail();
        Browser browser = new Browser(mvc);
        browser.register(email);
        reset(browser, requestToken(email), NEW_PASSWORD).andExpect(status().isNoContent());
        browser.get("/api/v1/auth/me").andExpect(status().isUnauthorized());
    }

    @Test
    void unknownEmailGetsTheSameAnswerButNoMail() throws Exception {
        String email = Browser.newEmail();
        forgot(new Browser(mvc), email).andExpect(status().isAccepted()).andExpect(content().string(""));
        assertThat(mail.next(email, 500)).isNull();
    }

    /** T-AUTH-6. */
    @Test
    void linkWorksUntilThirtyMinutes() throws Exception {
        String email = Browser.newEmail();
        new Browser(mvc).register(email);
        String token = requestToken(email);
        clock.advance(Duration.ofMinutes(30));
        reset(new Browser(mvc), token, NEW_PASSWORD).andExpect(jsonPath("$.code").value("INVALID_RESET_TOKEN"));
        clock.set(TestClock.START.plus(Duration.ofMinutes(30)).minusSeconds(1));
        reset(new Browser(mvc), token, NEW_PASSWORD).andExpect(status().isNoContent());
    }

    @Test
    void newLinkReplacesTheOldOne() throws Exception {
        String email = Browser.newEmail();
        new Browser(mvc).register(email);
        String first = requestToken(email);
        String second = requestToken(email);
        reset(new Browser(mvc), first, NEW_PASSWORD).andExpect(jsonPath("$.code").value("INVALID_RESET_TOKEN"));
        reset(new Browser(mvc), second, NEW_PASSWORD).andExpect(status().isNoContent());
    }

    @Test
    void sameLinkUsedTwiceAtOnceWorksOnlyOnce() throws Exception {
        String email = Browser.newEmail();
        new Browser(mvc).register(email);
        String token = requestToken(email);
        CyclicBarrier start = new CyclicBarrier(2);
        Callable<Integer> attempt = () -> {
            Browser browser = new Browser(mvc);
            start.await();
            return reset(browser, token, NEW_PASSWORD).andReturn().getResponse().getStatus();
        };
        try (ExecutorService executor = Executors.newFixedThreadPool(2)) {
            var first = executor.submit(attempt);
            var second = executor.submit(attempt);
            assertThat(List.of(first.get(), second.get())).containsExactlyInAnyOrder(204, 400);
        }
    }

    @ParameterizedTest
    @CsvSource({
            "'', matkhau123, matkhau123, token",
            "abc, ngan, ngan, newPassword",
            "abc, matkhau123, matkhau124, confirmPassword"})
    void invalidFormNamesTheField(String token, String password, String confirm, String field) throws Exception {
        new Browser(mvc).post("/api/v1/auth/reset-password", """
                        {"token": "%s", "newPassword": "%s", "confirmPassword": "%s"}""".formatted(token, password, confirm))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_FAILED"))
                .andExpect(jsonPath("$.errors.length()").value(1))
                .andExpect(jsonPath("$.errors[0].field").value(field));
    }

    @Test
    void mailServerFailureIsLoggedWithoutTheLinkOrAddress(CapturedOutput output) throws Exception {
        String email = Browser.newEmail();
        new Browser(mvc).register(email);
        mail.setFailing(true);
        forgot(new Browser(mvc), email).andExpect(status().isAccepted());
        for (int i = 0; i < 100 && !output.getAll().contains("Không gửi được email"); i++) {
            Thread.sleep(100);
        }
        assertThat(output.getAll()).contains("Không gửi được email").doesNotContain("reset-password?token=").doesNotContain(email);
    }

    @Test
    void requestsAreLimitedPerEmailAcrossIpsAndPerIp() throws Exception {
        String email = Browser.newEmail();
        for (int i = 0; i < 3; i++) {
            forgot(new Browser(mvc), email).andExpect(status().isAccepted());
        }
        forgot(new Browser(mvc), email).andExpect(status().isTooManyRequests());

        Browser guesser = new Browser(mvc);
        for (int i = 0; i < 10; i++) {
            reset(guesser, "token-bua-" + i, NEW_PASSWORD).andExpect(jsonPath("$.code").value("INVALID_RESET_TOKEN"));
            forgot(guesser, Browser.newEmail()).andExpect(status().isAccepted());
        }
        reset(guesser, "token-bua", NEW_PASSWORD).andExpect(status().isTooManyRequests());
        forgot(guesser, Browser.newEmail()).andExpect(status().isTooManyRequests());
    }

    @Test
    void cleanupKeepsTokensForSevenDaysAfterExpiry() throws Exception {
        String email = Browser.newEmail();
        new Browser(mvc).register(email);
        requestToken(email);
        String count = "SELECT count(*) FROM password_reset_tokens t JOIN users u ON u.id = t.user_id WHERE u.email = ?";
        clock.advance(Duration.ofDays(7).plusMinutes(30));
        cleanup.run();
        assertThat(jdbc.queryForObject(count, Integer.class, email)).isEqualTo(1);
        clock.advance(Duration.ofSeconds(1));
        cleanup.run();
        assertThat(jdbc.queryForObject(count, Integer.class, email)).isZero();
    }
}
