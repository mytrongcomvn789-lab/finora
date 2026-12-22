package vn.finora.support;

import jakarta.mail.Message;
import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;
import java.util.Map;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;
import org.springframework.mail.MailSendException;
import org.springframework.mail.javamail.JavaMailSenderImpl;

/** Giữ thư lại theo người nhận thay vì gửi đi. Thư được gửi ở luồng nền nên phải chờ. */
public final class FakeMailSender extends JavaMailSenderImpl {

    private final Map<String, BlockingQueue<MimeMessage>> inboxes = new ConcurrentHashMap<>();
    private volatile boolean failing;

    @Override
    protected void doSend(MimeMessage[] messages, Object[] originals) {
        if (failing) {
            throw new MailSendException("máy chủ mail không trả lời");
        }
        for (MimeMessage message : messages) {
            try {
                message.saveChanges();
                inbox(message.getRecipients(Message.RecipientType.TO)[0].toString()).add(message);
            } catch (MessagingException e) {
                throw new MailSendException("bad message", e);
            }
        }
    }

    public void setFailing(boolean failing) {
        this.failing = failing;
    }

    private BlockingQueue<MimeMessage> inbox(String email) {
        return inboxes.computeIfAbsent(email, key -> new LinkedBlockingQueue<>());
    }

    /** Thư tiếp theo của người nhận, hoặc null nếu không có trong thời gian chờ. */
    public MimeMessage next(String email, long waitMillis) throws InterruptedException {
        return inbox(email).poll(waitMillis, TimeUnit.MILLISECONDS);
    }
}
