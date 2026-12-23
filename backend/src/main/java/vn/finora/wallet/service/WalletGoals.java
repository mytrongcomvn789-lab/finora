package vn.finora.wallet.service;

import java.util.Collection;
import java.util.Map;

/** Mục tiêu tiết kiệm gắn với ví. Module tiết kiệm cài đặt, để ví không phụ thuộc ngược lại (docs/ARCHITECTURE.md §4.1). */
public interface WalletGoals {

    /** Id mục tiêu theo id ví; ví không gắn mục tiêu thì không có trong kết quả. */
    Map<Long, Long> findLinked(Long userId, Collection<Long> walletIds);
}
