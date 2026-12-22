package vn.finora.ledger.repository;

import java.math.BigDecimal;

/** Trạng thái ví đọc sau khi đã khoá dòng, nên không đổi cho tới hết transaction. */
public interface LockedWallet {

    Long getId();

    boolean isSavings();

    boolean isArchived();

    BigDecimal getCurrentBalance();
}
