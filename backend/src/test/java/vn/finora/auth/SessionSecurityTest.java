package vn.finora.auth;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.cookie;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import jakarta.servlet.http.Cookie;
import java.util.Arrays;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.session.FindByIndexNameSessionRepository;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import vn.finora.support.IntegrationTest;

/** Phiên và CSRF qua cookie thật, không dùng tiện ích giả lập đăng nhập của spring-security-test. */
@IntegrationTest
class SessionSecurityTest {

    private static final String SECRET = "test-only-proxy-secret-0123456789abcdef";

    @Autowired
    private MockMvc mvc;

    @Autowired
    private FindByIndexNameSessionRepository<?> sessions;

    private Cookie fetchCsrf() throws Exception {
        return mvc.perform(get("/api/v1/auth/csrf")).andExpect(status().isNoContent()).andReturn().getResponse().getCookie("XSRF-TOKEN");
    }

    /** Khi đổi token, response xoá cookie cũ rồi đặt cookie mới; trình duyệt giữ cookie cuối cùng. */
    private static Cookie csrfOf(MockHttpServletResponse response) {
        return Arrays.stream(response.getCookies()).filter(cookie -> cookie.getName().equals("XSRF-TOKEN"))
                .reduce((earlier, later) -> later).orElseThrow();
    }

    private static MockHttpServletRequestBuilder loginRequest(long userId) {
        return post("/api/v1/spike/login").contentType(MediaType.APPLICATION_JSON).content("{\"userId\":" + userId + "}");
    }

    private MockHttpServletResponse login(long userId) throws Exception {
        Cookie csrf = fetchCsrf();
        return mvc.perform(loginRequest(userId).cookie(csrf).header("X-XSRF-TOKEN", csrf.getValue()))
                .andExpect(status().isNoContent()).andReturn().getResponse();
    }

    @Test
    void csrfCookieIsReadableByJavaScriptAndSessionCookieIsNot() throws Exception {
        mvc.perform(get("/api/v1/auth/csrf"))
                .andExpect(cookie().httpOnly("XSRF-TOKEN", false))
                .andExpect(cookie().path("XSRF-TOKEN", "/"))
                .andExpect(cookie().sameSite("XSRF-TOKEN", "Lax"))
                .andExpect(cookie().doesNotExist("FINORA_SESSION"));
        Cookie session = login(7).getCookie("FINORA_SESSION");
        assertThat(session.isHttpOnly()).isTrue();
        assertThat(session.getPath()).isEqualTo("/");
        assertThat(session.getAttribute("SameSite")).isEqualTo("Lax");
        assertThat(session.getDomain()).isNull();
    }

    @Test
    void privateEndpointsNeedSession() throws Exception {
        for (String path : new String[] {"/api/v1/spike/me", "/api/v1/khong-ton-tai", "/"}) {
            mvc.perform(get(path)).andExpect(status().isUnauthorized())
                    .andExpect(jsonPath("$.code").value("UNAUTHENTICATED"))
                    .andExpect(jsonPath("$.traceId").isNotEmpty())
                    .andExpect(header().doesNotExist("WWW-Authenticate"))
                    .andExpect(cookie().doesNotExist("FINORA_SESSION"));
        }
        mvc.perform(get("/api/v1/spike/me").cookie(new Cookie("FINORA_SESSION", "Z2lhLW1hbw=="))).andExpect(status().isUnauthorized());
    }

    @Test
    void writesNeedMatchingCsrfToken() throws Exception {
        Cookie csrf = fetchCsrf();
        mvc.perform(loginRequest(7)).andExpect(status().isForbidden()).andExpect(jsonPath("$.code").value("CSRF_INVALID"));
        mvc.perform(loginRequest(7).cookie(csrf)).andExpect(status().isForbidden());
        mvc.perform(loginRequest(7).cookie(csrf).header("X-XSRF-TOKEN", "sai")).andExpect(status().isForbidden());
        mvc.perform(loginRequest(7).header("X-XSRF-TOKEN", csrf.getValue())).andExpect(status().isForbidden());
    }

    @Test
    void loginKeepsUserAndRotatesCsrfToken() throws Exception {
        Cookie before = fetchCsrf();
        MockHttpServletResponse response = mvc.perform(loginRequest(42).cookie(before).header("X-XSRF-TOKEN", before.getValue()))
                .andReturn().getResponse();
        assertThat(csrfOf(response).getValue()).isNotBlank().isNotEqualTo(before.getValue());
        mvc.perform(get("/api/v1/spike/me").cookie(response.getCookie("FINORA_SESSION")))
                .andExpect(status().isOk()).andExpect(jsonPath("$.userId").value(42));
        assertThat(sessions.findByPrincipalName("42")).isNotEmpty();
    }

    @Test
    void loginAgainChangesSessionId() throws Exception {
        MockHttpServletResponse first = login(43);
        Cookie csrf = csrfOf(first);
        Cookie second = mvc.perform(loginRequest(44).cookie(first.getCookie("FINORA_SESSION"), csrf).header("X-XSRF-TOKEN", csrf.getValue()))
                .andExpect(status().isNoContent()).andReturn().getResponse().getCookie("FINORA_SESSION");
        assertThat(second.getValue()).isNotEqualTo(first.getCookie("FINORA_SESSION").getValue());
        mvc.perform(get("/api/v1/spike/me").cookie(first.getCookie("FINORA_SESSION"))).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/v1/spike/me").cookie(second)).andExpect(jsonPath("$.userId").value(44));
    }

    @Test
    void logoutDestroysSessionImmediately() throws Exception {
        MockHttpServletResponse response = login(45);
        Cookie session = response.getCookie("FINORA_SESSION");
        Cookie csrf = csrfOf(response);
        mvc.perform(post("/api/v1/auth/logout").cookie(session, csrf)).andExpect(status().isForbidden());
        mvc.perform(post("/api/v1/auth/logout").cookie(session, csrf).header("X-XSRF-TOKEN", csrf.getValue()))
                .andExpect(status().isNoContent())
                .andExpect(cookie().maxAge("FINORA_SESSION", 0));
        mvc.perform(get("/api/v1/spike/me").cookie(session)).andExpect(status().isUnauthorized());
        assertThat(sessions.findByPrincipalName("45")).isEmpty();
    }

    @Test
    void logoutWithoutSessionStillSucceeds() throws Exception {
        Cookie csrf = fetchCsrf();
        mvc.perform(post("/api/v1/auth/logout").cookie(csrf).header("X-XSRF-TOKEN", csrf.getValue())).andExpect(status().isNoContent());
    }

    @Test
    void clientIpIsTrustedOnlyWithProxySecret() throws Exception {
        Cookie session = login(46).getCookie("FINORA_SESSION");
        mvc.perform(get("/api/v1/spike/me").cookie(session).header("X-Finora-Client-IP", "203.0.113.9").header("X-Finora-Proxy-Secret", SECRET))
                .andExpect(jsonPath("$.clientIp").value("203.0.113.9")).andExpect(jsonPath("$.viaTrustedProxy").value(true));
        for (String wrong : new String[] {"", "sai", SECRET + "x"}) {
            mvc.perform(get("/api/v1/spike/me").cookie(session).header("X-Finora-Client-IP", "203.0.113.9").header("X-Finora-Proxy-Secret", wrong))
                    .andExpect(jsonPath("$.clientIp").value("127.0.0.1")).andExpect(jsonPath("$.viaTrustedProxy").value(false));
        }
    }

    @Test
    void crossOriginRequestsGetNoCorsHeaders() throws Exception {
        mvc.perform(get("/api/v1/auth/csrf").header("Origin", "https://evil.example"))
                .andExpect(header().doesNotExist("Access-Control-Allow-Origin"));
    }
}
