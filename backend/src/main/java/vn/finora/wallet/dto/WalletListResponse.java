package vn.finora.wallet.dto;

import java.math.BigDecimal;
import java.util.List;

/** {@code totalBalance} luôn là tổng các ví đang hoạt động, không phụ thuộc bộ lọc. */
public record WalletListResponse(List<WalletResponse> items, BigDecimal totalBalance) {
}
