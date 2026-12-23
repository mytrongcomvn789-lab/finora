package vn.finora.report.service;

import java.util.List;
import vn.finora.report.dto.OverviewResponse.BudgetUsage;

/** Phần ngân sách của trang Tổng quan. Module ngân sách cài đặt, vì nó đã phụ thuộc vào báo cáo để tính số đã chi. */
public interface OverviewBudgets {

    /** Kỳ hiện tại của các ngân sách đang hiệu lực, dùng nhiều nhất trước. */
    List<BudgetUsage> current(Long userId);
}
