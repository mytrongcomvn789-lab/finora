package vn.finora.user.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import vn.finora.user.entity.UserPreferences;

public interface UserPreferencesRepository extends JpaRepository<UserPreferences, Long> {
}
