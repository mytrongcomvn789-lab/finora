package vn.finora.support;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.request;

import jakarta.servlet.http.Cookie;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

/** Trình duyệt tối giản cho test API: tự giữ cookie và gửi CSRF token như {@code lib/api-client.ts}. */
public final class Browser {

    public static final String PASSWORD = "matkhau123";

    private static final AtomicInteger NEXT_IP = new AtomicInteger();

    /** Mỗi trình duyệt một IP, để rate limit của test này không chặn test khác. */
    private final String ip = ipOf(NEXT_IP.incrementAndGet());
    private final MockMvc mvc;
    private final Map<String, Cookie> cookies = new LinkedHashMap<>();

    public Browser(MockMvc mvc) throws Exception {
        this.mvc = mvc;
        get("/api/v1/auth/csrf");
    }

    private static String ipOf(int number) {
        return "10.%d.%d.%d".formatted(number >> 16 & 255, number >> 8 & 255, number & 255);
    }

    /** Trình duyệt đã đăng ký và đăng nhập bằng một người dùng mới. */
    public static Browser registered(MockMvc mvc) throws Exception {
        Browser browser = new Browser(mvc);
        browser.register(newEmail());
        return browser;
    }

    public static String newEmail() {
        return "user-" + UUID.randomUUID() + "@example.com";
    }

    public ResultActions register(String email) throws Exception {
        return post("/api/v1/auth/register", """
                {"fullName": "Nguyễn Văn An", "email": "%s", "password": "%s", "confirmPassword": "%s"}""".formatted(email, PASSWORD, PASSWORD));
    }

    public ResultActions login(String email, String password) throws Exception {
        return post("/api/v1/auth/login", """
                {"email": "%s", "password": "%s"}""".formatted(email, password));
    }

    public ResultActions get(String path) throws Exception {
        return send(HttpMethod.GET, path, null);
    }

    public ResultActions post(String path, String json) throws Exception {
        return send(HttpMethod.POST, path, json);
    }

    public ResultActions put(String path, String json) throws Exception {
        return send(HttpMethod.PUT, path, json);
    }

    public ResultActions patch(String path) throws Exception {
        return send(HttpMethod.PATCH, path, null);
    }

    public ResultActions delete(String path) throws Exception {
        return send(HttpMethod.DELETE, path, null);
    }

    private ResultActions send(HttpMethod method, String path, String json) throws Exception {
        MockHttpServletRequestBuilder builder = request(method, path).remoteAddress(ip);
        if (!cookies.isEmpty()) {
            builder.cookie(cookies.values().toArray(Cookie[]::new));
        }
        if (method != HttpMethod.GET && cookies.containsKey("XSRF-TOKEN")) {
            builder.header("X-XSRF-TOKEN", cookies.get("XSRF-TOKEN").getValue());
        }
        if (json != null) {
            builder.contentType(MediaType.APPLICATION_JSON).content(json);
        }
        ResultActions result = mvc.perform(builder);
        // Khi đổi CSRF token, response xoá cookie cũ rồi đặt cookie mới, nên phải xử lý theo thứ tự
        for (Cookie cookie : result.andReturn().getResponse().getCookies()) {
            if (cookie.getMaxAge() == 0) {
                cookies.remove(cookie.getName());
            } else {
                cookies.put(cookie.getName(), cookie);
            }
        }
        return result;
    }

    public Cookie cookie(String name) {
        return cookies.get(name);
    }

    public void setCookie(Cookie cookie) {
        cookies.put(cookie.getName(), cookie);
    }
}
