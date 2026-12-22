package vn.finora.user.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import vn.finora.user.entity.UserPreferences;

public interface UserPreferencesRepository extends JpaRepository<UserPreferences, Long> {

    @Modifying
    @Query("UPDATE UserPreferences p SET p.defaultWalletId = NULL WHERE p.userId = :userId AND p.defaultWalletId = :walletId")
    void clearDefaultWallet(Long userId, Long walletId);
}
