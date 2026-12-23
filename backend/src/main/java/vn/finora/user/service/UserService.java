package vn.finora.user.service;

import java.time.Clock;
import java.util.Optional;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import vn.finora.category.service.DefaultCategories;
import vn.finora.common.error.ApiException;
import vn.finora.common.error.ErrorCode;
import vn.finora.common.security.UserSessions;
import vn.finora.user.entity.User;
import vn.finora.user.entity.UserPreferences;
import vn.finora.user.repository.UserPreferencesRepository;
import vn.finora.user.repository.UserRepository;

@Service
public class UserService {

    private final UserRepository users;
    private final UserPreferencesRepository preferences;
    private final DefaultCategories defaultCategories;
    private final UserSessions sessions;
    private final ApplicationEventPublisher events;
    private final Clock clock;

    UserService(UserRepository users, UserPreferencesRepository preferences, DefaultCategories defaultCategories,
            UserSessions sessions, ApplicationEventPublisher events, Clock clock) {
        this.users = users;
        this.preferences = preferences;
        this.defaultCategories = defaultCategories;
        this.sessions = sessions;
        this.events = events;
        this.clock = clock;
    }

    /** Tạo người dùng cùng tuỳ chọn và danh mục mặc định: có đủ cả ba hoặc không có gì. */
    @Transactional
    public User create(String fullName, String email, String passwordHash) {
        User user = users.saveAndFlush(new User(email, passwordHash, fullName, clock.instant()));
        preferences.save(new UserPreferences(user.getId()));
        defaultCategories.createFor(user.getId());
        return user;
    }

    /** Khoá trước khi đọc: Hibernate ghi lại mọi cột, nên nếu không sẽ đè mật khẩu vừa đổi ở request khác. */
    @Transactional
    public User rename(Long userId, String fullName) {
        User user = users.lockById(userId).orElseThrow(() -> new ApiException(ErrorCode.NOT_FOUND));
        user.rename(fullName);
        return user;
    }

    /** Bỏ ví mặc định nếu đang là ví này. */
    @Transactional(propagation = Propagation.MANDATORY)
    public void clearDefaultWallet(Long userId, Long walletId) {
        preferences.clearDefaultWallet(userId, walletId);
    }

    /**
     * Đổi mật khẩu và huỷ các phiên khác: có đủ cả hai hoặc không có gì.
     *
     * @param verifiedHash hash mà mật khẩu hiện tại đã được đối chiếu
     * @return false nếu mật khẩu đã bị đổi ở nơi khác từ lúc đối chiếu
     */
    @Transactional
    public boolean changePassword(Long userId, String verifiedHash, String newHash, String keptSessionId) {
        Optional<User> user = users.lockById(userId).filter(found -> found.getPasswordHash().equals(verifiedHash));
        user.ifPresent(found -> {
            found.changePassword(newHash, clock.instant());
            sessions.deleteAllExcept(userId, keptSessionId);
            events.publishEvent(new PasswordChangedEvent(userId));
        });
        return user.isPresent();
    }
}
