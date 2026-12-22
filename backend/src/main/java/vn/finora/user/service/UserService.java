package vn.finora.user.service;

import java.time.Clock;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.finora.category.service.DefaultCategories;
import vn.finora.user.entity.User;
import vn.finora.user.entity.UserPreferences;
import vn.finora.user.repository.UserPreferencesRepository;
import vn.finora.user.repository.UserRepository;

@Service
public class UserService {

    private final UserRepository users;
    private final UserPreferencesRepository preferences;
    private final DefaultCategories defaultCategories;
    private final Clock clock;

    UserService(UserRepository users, UserPreferencesRepository preferences, DefaultCategories defaultCategories, Clock clock) {
        this.users = users;
        this.preferences = preferences;
        this.defaultCategories = defaultCategories;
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
}
