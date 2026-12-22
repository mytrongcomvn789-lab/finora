package vn.finora.auth.repository;

import java.time.Instant;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import vn.finora.auth.entity.PasswordResetToken;

public interface PasswordResetTokenRepository extends JpaRepository<PasswordResetToken, Long> {

    /** Không lọc theo người dùng: người đặt lại mật khẩu chưa đăng nhập, token chính là thứ xác định họ. */
    @Query("select t.userId from PasswordResetToken t where t.tokenHash = :tokenHash")
    Optional<Long> findUserId(String tokenHash);

    Optional<PasswordResetToken> findByTokenHashAndUserId(String tokenHash, Long userId);

    @Modifying
    @Query("update PasswordResetToken t set t.usedAt = :now where t.userId = :userId and t.usedAt is null")
    void invalidateAll(Long userId, Instant now);

    @Modifying
    @Query("delete from PasswordResetToken t where t.expiresAt < :before")
    int deleteExpiredBefore(Instant before);
}
