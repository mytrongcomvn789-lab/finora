package vn.finora.config;

import java.time.Duration;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.session.web.http.CookieSerializer;
import org.springframework.session.web.http.DefaultCookieSerializer;

/**
 * Cookie phiên (docs/ARCHITECTURE.md §5.2). Khai báo bằng code thay vì {@code server.servlet.session.cookie.*}
 * để MockMvc trong test dùng đúng cấu hình như server thật.
 */
@Configuration(proxyBeanMethods = false)
public class SessionConfig {

    /**
     * Cookie sống lâu để đóng trình duyệt không mất đăng nhập. Hạn thật do server giữ: 7 ngày từ lần dùng cuối
     * ({@code spring.session.timeout}). Không đặt cookie 7 ngày vì Spring chỉ gửi cookie lúc đăng nhập, người dùng
     * hằng ngày sẽ bị đăng xuất sau một tuần. 400 ngày là mức tối đa trình duyệt cho phép.
     */
    private static final int COOKIE_MAX_AGE_SECONDS = (int) Duration.ofDays(400).toSeconds();

    @Bean
    CookieSerializer cookieSerializer(@Value("${finora.cookies.secure}") boolean secure) {
        DefaultCookieSerializer serializer = new DefaultCookieSerializer();
        serializer.setCookieName("FINORA_SESSION");
        serializer.setCookiePath("/");
        serializer.setUseHttpOnlyCookie(true);
        serializer.setSameSite("Lax");
        serializer.setUseSecureCookie(secure);
        serializer.setCookieMaxAge(COOKIE_MAX_AGE_SECONDS);
        return serializer;
    }
}
