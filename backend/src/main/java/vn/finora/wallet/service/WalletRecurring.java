package vn.finora.wallet.service;

/** Quy tắc định kỳ dùng ví. Module định kỳ cài đặt, để ví không phụ thuộc ngược lại (docs/ARCHITECTURE.md §4.1). */
public interface WalletRecurring {

    /** Có quy tắc nào dùng ví này, dù là ví nguồn hay ví đích và ở bất kỳ trạng thái nào. */
    boolean isUsed(Long userId, Long walletId);
}
