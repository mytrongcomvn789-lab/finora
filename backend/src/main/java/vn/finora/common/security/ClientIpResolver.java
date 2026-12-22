package vn.finora.common.security;

import jakarta.servlet.http.HttpServletRequest;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

/**
 * IP thật của người dùng, dùng cho rate limit. Backend gọi trực tiếp được từ Internet nên chỉ tin
 * {@value #CLIENT_IP_HEADER} khi kèm đúng khoá mà Next.js gửi (docs/ARCHITECTURE.md §5.1).
 */
@Component
public class ClientIpResolver {

    public static final String CLIENT_IP_HEADER = "X-Finora-Client-IP";
    public static final String PROXY_SECRET_HEADER = "X-Finora-Proxy-Secret";

    private final byte[] sharedSecret;

    public ClientIpResolver(ProxyProperties properties) {
        this.sharedSecret = properties.sharedSecret().getBytes(StandardCharsets.UTF_8);
    }

    public String resolve(HttpServletRequest request) {
        String forwarded = request.getHeader(CLIENT_IP_HEADER);
        return StringUtils.hasText(forwarded) && isFromTrustedProxy(request) ? forwarded.trim() : request.getRemoteAddr();
    }

    public boolean isFromTrustedProxy(HttpServletRequest request) {
        String secret = request.getHeader(PROXY_SECRET_HEADER);
        // MessageDigest.isEqual so sánh trong thời gian không phụ thuộc vị trí sai
        return secret != null && MessageDigest.isEqual(secret.getBytes(StandardCharsets.UTF_8), sharedSecret);
    }
}
