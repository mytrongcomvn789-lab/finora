package vn.finora.notification.repository;

import java.time.Instant;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import vn.finora.notification.entity.Notification;

public interface NotificationRepository extends JpaRepository<Notification, Long> {

    /** @param read null là lấy cả đã đọc và chưa đọc */
    @Query("""
            SELECT n FROM Notification n WHERE n.userId = :userId AND (:read IS NULL OR n.read = :read)
            ORDER BY n.createdAt DESC, n.id DESC""")
    Page<Notification> findNewest(Long userId, Boolean read, Pageable pageable);

    Optional<Notification> findByIdAndUserId(Long id, Long userId);

    long countByUserIdAndReadFalse(Long userId);

    @Modifying
    @Query("UPDATE Notification n SET n.read = TRUE, n.readAt = :now, n.updatedAt = :now WHERE n.userId = :userId AND n.read = FALSE")
    int markAllRead(Long userId, Instant now);

    /**
     * Phải lặp lại điều kiện của index một phần thì PostgreSQL mới nhận ra.
     *
     * @param dedupKey null là không chống trùng
     * @return 0 nếu việc này đã được thông báo
     */
    @Modifying
    @Query(nativeQuery = true, value = """
            INSERT INTO notifications (user_id, type, title, body, link, dedup_key, created_at, updated_at)
            VALUES (:userId, :type, :title, :body, :link, CAST(:dedupKey AS VARCHAR), :now, :now)
            ON CONFLICT (user_id, dedup_key) WHERE dedup_key IS NOT NULL DO NOTHING""")
    int insertIfNew(Long userId, String type, String title, String body, String link, String dedupKey, Instant now);
}
