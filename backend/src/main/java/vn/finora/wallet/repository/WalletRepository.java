package vn.finora.wallet.repository;

import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import vn.finora.wallet.entity.Wallet;

public interface WalletRepository extends JpaRepository<Wallet, Long> {

    Optional<Wallet> findByIdAndUserId(Long id, Long userId);
}
