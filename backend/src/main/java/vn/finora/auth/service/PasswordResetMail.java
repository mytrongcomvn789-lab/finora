package vn.finora.auth.service;

import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;
import java.io.UnsupportedEncodingException;
import java.util.Locale;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.NestedExceptionUtils;
import org.springframework.mail.MailException;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Component;
import org.thymeleaf.ITemplateEngine;
import org.thymeleaf.context.Context;
import vn.finora.config.MailProperties;

/** Thư không ghi họ tên: ai cũng đăng ký được bằng email người khác, tên có thể chứa lời lừa đảo. */
@Component
class PasswordResetMail {

    private static final Logger log = LoggerFactory.getLogger(PasswordResetMail.class);
    private static final String SUBJECT = "Đặt lại mật khẩu Finora";

    private final JavaMailSender sender;
    private final ITemplateEngine templates;
    private final MailProperties properties;

    PasswordResetMail(JavaMailSender sender, ITemplateEngine templates, MailProperties properties) {
        this.sender = sender;
        this.templates = templates;
        this.properties = properties;
    }

    /** Lỗi gửi chỉ ghi log: người dùng đã nhận phản hồi từ trước và có thể yêu cầu lại. */
    void send(String email, String token) {
        try {
            sender.send(compose(email, properties.baseUrl() + "/reset-password?token=" + token));
        } catch (MailException | MessagingException | UnsupportedEncodingException e) {
            // Thông báo của máy chủ mail có thể chứa địa chỉ người nhận
            String reason = String.valueOf(NestedExceptionUtils.getMostSpecificCause(e).getMessage());
            log.error("Không gửi được email đặt lại mật khẩu: {}", reason.replace(email, mask(email)));
        }
    }

    private MimeMessage compose(String email, String link) throws MessagingException, UnsupportedEncodingException {
        long minutes = PasswordResetTokens.VALIDITY.toMinutes();
        String text = """
                Xin chào,

                Chúng tôi nhận được yêu cầu đặt lại mật khẩu cho tài khoản Finora dùng email này.
                Mở liên kết sau để đặt mật khẩu mới:

                %s

                Liên kết hết hạn sau %d phút và chỉ dùng được một lần.
                Nếu bạn không yêu cầu, hãy bỏ qua email này. Mật khẩu của bạn không thay đổi.
                """.formatted(link, minutes);
        String html = templates.process("mail/password-reset", new Context(Locale.of("vi"), Map.of("link", link, "minutes", minutes)));
        MimeMessage message = sender.createMimeMessage();
        MimeMessageHelper helper = new MimeMessageHelper(message, true, "UTF-8");
        helper.setFrom(properties.from(), "Finora");
        helper.setTo(email);
        helper.setSubject(SUBJECT);
        helper.setText(text, html);
        return message;
    }

    static String mask(String email) {
        return email.charAt(0) + "***" + email.substring(email.indexOf('@'));
    }
}
