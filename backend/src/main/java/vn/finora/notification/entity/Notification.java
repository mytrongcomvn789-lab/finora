package vn.finora.notification.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;

/** Chỉ đọc và đánh dấu đã đọc qua entity; ghi mới bằng {@code NotificationRepository.insertIfNew} để chống trùng. */
@Entity
@Table(name = "notifications")
public class Notification {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, updatable = false)
    private Long userId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, updatable = false, length = 40)
    private NotificationType type;

    @Column(nullable = false, updatable = false, length = 150)
    private String title;

    @Column(nullable = false, updatable = false, length = 1000)
    private String body;

    @Column(updatable = false)
    private String link;

    @Column(name = "is_read", nullable = false)
    private boolean read;

    private Instant readAt;

    @Column(updatable = false, length = 150)
    private String dedupKey;

    @Column(nullable = false, updatable = false)
    private Instant createdAt;

    @Column(nullable = false)
    private Instant updatedAt;

    protected Notification() {
    }

    /** Đọc lại lần nữa thì giữ thời điểm đọc đầu tiên. */
    public void markRead(Instant at) {
        if (!read) {
            read = true;
            readAt = at;
            updatedAt = at;
        }
    }

    public Long getId() {
        return id;
    }

    public NotificationType getType() {
        return type;
    }

    public String getTitle() {
        return title;
    }

    public String getBody() {
        return body;
    }

    public String getLink() {
        return link;
    }

    public boolean isRead() {
        return read;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}
