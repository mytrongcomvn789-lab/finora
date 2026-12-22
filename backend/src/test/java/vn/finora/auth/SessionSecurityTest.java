package vn.finora.auth;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.cookie;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import jakarta.servlet.http.Cookie;
import java.time.Duration;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.session.FindByIndexNameSessionRepository;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import vn.finora.support.Browser;
import vn.finora.support.IntegrationTest;

/** Phiên và CSRF qua cookie thật, không dùng tiện ích giả lập đăng nhập của spring-security-test. */
@IntegrationTest
class SessionSecurityTest {

    private static final String ME = "/api/v1/auth/me";

    @Autowired
    private MockMvc mvc;

    @Autowired
    private FindByIndexNameSessionRepository<?> sessions;

    @Autowired
    private JdbcTemplate jdbc;

    private static String userId(Browser browser) throws Exception {
        return JsonPath.read(browser.get(ME).andReturn().getResponse().getContentAsString(), "$.id").toString();
    }

    @Test
    void csrfCookieIsReadableByJavaScriptAndSessionCookieIsNot() throws Exception {
        mvc.perform(get("/api/v1/auth/csrf"))
                .andExpect(cookie().httpOnly("XSRF-TOKEN", false))
                .andExpect(cookie().path("XSRF-TOKEN", "/"))
                .andExpect(cookie().sameSite("XSRF-TOKEN", "Lax"))
                .andExpect(cookie().doesNotExist("FINORA_SESSION"));
        Cookie session = Browser.registered(mvc).cookie("FINORA_SESSION");
        assertThat(session.isHttpOnly()).isTrue();
        assertThat(session.getPath()).isEqualTo("/");
        assertThat(session.getAttribute("SameSite")).isEqualTo("Lax");
        assertThat(session.getDomain()).isNull();
    }

    @Test
    void privateEndpointsNeedSession() throws Exception {
        for (String path : new String[] {ME, "/api/v1/khong-ton-tai", "/"}) {
            mvc.perform(get(path)).andExpect(status().isUnauthorized())
                    .andExpect(jsonPath("$.code").value("UNAUTHENTICATED"))
                    .andExpect(jsonPath("$.traceId").isNotEmpty())
                    .andExpect(header().doesNotExist("WWW-Authenticate"))
                    .andExpect(cookie().doesNotExist("FINORA_SESSION"));
        }
        mvc.perform(get(ME).cookie(new Cookie("FINORA_SESSION", "Z2lhLW1hbw=="))).andExpect(status().isUnauthorized());
    }

    @Test
    void writesNeedMatchingCsrfToken() throws Exception {
        Cookie csrf = new Browser(mvc).cookie("XSRF-TOKEN");
        mvc.perform(login()).andExpect(status().isForbidden()).andExpect(jsonPath("$.code").value("CSRF_INVALID"));
        mvc.perform(login().cookie(csrf)).andExpect(status().isForbidden());
        mvc.perform(login().cookie(csrf).header("X-XSRF-TOKEN", "sai")).andExpect(status().isForbidden());
        mvc.perform(login().header("X-XSRF-TOKEN", csrf.getValue())).andExpect(status().isForbidden());
    }

    private static MockHttpServletRequestBuilder login() {
        return post("/api/v1/auth/login").contentType(MediaType.APPLICATION_JSON).content("""
                {"email": "a@example.com", "password": "x"}""");
    }

    @Test
    void loginRotatesCsrfTokenAndIndexesSessionByUserId() throws Exception {
        Browser browser = new Browser(mvc);
        String before = browser.cookie("XSRF-TOKEN").getValue();
        browser.register(Browser.newEmail()).andExpect(status().isCreated());
        assertThat(browser.cookie("XSRF-TOKEN").getValue()).isNotBlank().isNotEqualTo(before);
        assertThat(sessions.findByPrincipalName(userId(browser))).hasSize(1);
    }

    @Test
    void loginAgainChangesSessionId() throws Exception {
        String email = Browser.newEmail();
        new Browser(mvc).register(email);
        Browser browser = Browser.registered(mvc);
        Cookie first = browser.cookie("FINORA_SESSION");
        browser.login(email, Browser.PASSWORD).andExpect(status().isOk());
        assertThat(browser.cookie("FINORA_SESSION").getValue()).isNotEqualTo(first.getValue());
        mvc.perform(get(ME).cookie(first)).andExpect(status().isUnauthorized());
        browser.get(ME).andExpect(jsonPath("$.email").value(email));
    }

    @Test
    void logoutDestroysSessionImmediately() throws Exception {
        Browser browser = Browser.registered(mvc);
        String userId = userId(browser);
        Cookie session = browser.cookie("FINORA_SESSION");
        mvc.perform(post("/api/v1/auth/logout").cookie(session, browser.cookie("XSRF-TOKEN"))).andExpect(status().isForbidden());
        browser.post("/api/v1/auth/logout", null).andExpect(status().isNoContent()).andExpect(cookie().maxAge("FINORA_SESSION", 0));
        mvc.perform(get(ME).cookie(session)).andExpect(status().isUnauthorized());
        assertThat(sessions.findByPrincipalName(userId)).isEmpty();
    }

    @Test
    void logoutWithoutSessionStillSucceeds() throws Exception {
        new Browser(mvc).post("/api/v1/auth/logout", null).andExpect(status().isNoContent());
    }

    /** Cookie còn sau khi đóng trình duyệt; hạn thật do server giữ, tính từ lần dùng cuối. */
    @Test
    void sessionSurvivesBrowserRestartButExpiresAfterSevenIdleDays() throws Exception {
        Browser browser = Browser.registered(mvc);
        assertThat(browser.cookie("FINORA_SESSION").getMaxAge()).isGreaterThan((int) Duration.ofDays(30).toSeconds());
        String userId = userId(browser);

        for (int i = 0; i < 2; i++) { // dùng lại sau 6 ngày, hai lần liên tiếp: tổng 12 ngày vẫn còn đăng nhập
            idleFor(userId, Duration.ofDays(6));
            browser.get(ME).andExpect(status().isOk());
        }
        idleFor(userId, Duration.ofDays(7).plusMinutes(1));
        browser.get(ME).andExpect(status().isUnauthorized());
    }

    /** Spring Session dùng đồng hồ hệ thống nên phải lùi thời điểm trong database. */
    private void idleFor(String userId, Duration idle) {
        int updated = jdbc.update("""
                UPDATE spring_session SET last_access_time = ?, expiry_time = ? + max_inactive_interval * 1000::bigint
                WHERE principal_name = ?""", System.currentTimeMillis() - idle.toMillis(), System.currentTimeMillis() - idle.toMillis(), userId);
        assertThat(updated).isEqualTo(1);
    }

    @Test
    void crossOriginRequestsGetNoCorsHeaders() throws Exception {
        mvc.perform(get("/api/v1/auth/csrf").header("Origin", "https://evil.example"))
                .andExpect(header().doesNotExist("Access-Control-Allow-Origin"));
    }
}
