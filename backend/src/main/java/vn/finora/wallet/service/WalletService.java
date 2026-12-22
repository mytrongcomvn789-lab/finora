package vn.finora.wallet.service;

import java.util.Collection;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.finora.wallet.entity.Wallet;
import vn.finora.wallet.repository.WalletRepository;

@Service
public class WalletService {

    private final WalletRepository wallets;

    WalletService(WalletRepository wallets) {
        this.wallets = wallets;
    }

    /** Ví theo id; ví của người khác không có trong kết quả. */
    @Transactional(readOnly = true)
    public Map<Long, Wallet> findAll(Long userId, Collection<Long> ids) {
        return wallets.findByUserIdAndIdIn(userId, ids).stream().collect(Collectors.toMap(Wallet::getId, Function.identity()));
    }
}
