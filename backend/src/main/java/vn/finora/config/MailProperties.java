package vn.finora.config;

import java.net.URI;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.Name;

/** Địa chỉ frontend đặt trong liên kết email và địa chỉ người gửi. */
@ConfigurationProperties("finora")
public record MailProperties(String baseUrl, @Name("mail") Sender sender) {

    public record Sender(String from) {
    }

    public MailProperties {
        URI uri = baseUrl == null ? null : URI.create(baseUrl);
        if (uri == null || uri.getHost() == null || !("http".equals(uri.getScheme()) || "https".equals(uri.getScheme()))) {
            throw new IllegalArgumentException("APP_BASE_URL phải là địa chỉ đầy đủ, ví dụ https://finora.example.com");
        }
        if (sender == null || sender.from() == null || !sender.from().contains("@")) {
            throw new IllegalArgumentException("MAIL_FROM phải là một địa chỉ email");
        }
        baseUrl = baseUrl.replaceAll("/+$", "");
    }

    public String from() {
        return sender.from();
    }
}
