package vn.finora.config;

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

    @Bean
    CookieSerializer cookieSerializer(@Value("${finora.cookies.secure}") boolean secure) {
        DefaultCookieSerializer serializer = new DefaultCookieSerializer();
        serializer.setCookieName("FINORA_SESSION");
        serializer.setCookiePath("/");
        serializer.setUseHttpOnlyCookie(true);
        serializer.setSameSite("Lax");
        serializer.setUseSecureCookie(secure);
        return serializer;
    }
}
