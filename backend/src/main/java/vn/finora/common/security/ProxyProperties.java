package vn.finora.common.security;

import java.nio.charset.StandardCharsets;
import org.springframework.boot.context.properties.ConfigurationProperties;

/** Khoá dùng chung giữa Next.js và backend. Khoá yếu hoặc còn giá trị mẫu thì không cho khởi động. */
@ConfigurationProperties("finora.proxy")
public record ProxyProperties(String sharedSecret) {

    private static final int MIN_BYTES = 32;

    public ProxyProperties {
        if (sharedSecret == null || sharedSecret.startsWith("change-me")
                || sharedSecret.getBytes(StandardCharsets.UTF_8).length < MIN_BYTES) {
            throw new IllegalArgumentException("PROXY_SHARED_SECRET phải là chuỗi ngẫu nhiên từ " + MIN_BYTES
                    + " byte trở lên, tạo bằng: openssl rand -hex 32");
        }
    }

    /** Không để lộ khoá khi object bị ghi ra log. */
    @Override
    public String toString() {
        return "ProxyProperties[sharedSecret=***]";
    }
}
