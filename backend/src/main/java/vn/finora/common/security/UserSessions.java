package vn.finora.common.security;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/**
 * Huỷ phiên đăng nhập của một người dùng. Xoá thẳng trong bảng thay vì qua repository của Spring Session, vì
 * repository đó tự mở transaction riêng: đổi mật khẩu và huỷ phiên phải cùng thành công hoặc cùng thất bại.
 */
@Component
public class UserSessions {

    private final JdbcTemplate jdbc;

    UserSessions(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public void deleteAll(long userId) {
        // SessionLogin dùng id người dùng làm principal name
        jdbc.update("DELETE FROM spring_session WHERE principal_name = ?", Long.toString(userId));
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public void deleteAllExcept(long userId, String sessionId) {
        jdbc.update("DELETE FROM spring_session WHERE principal_name = ? AND session_id <> ?", Long.toString(userId), sessionId);
    }
}
