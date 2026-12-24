package vn.finora.report.service;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.finora.category.entity.CategoryType;
import vn.finora.report.dto.CashFlowResponse;
import vn.finora.report.dto.CategoryReportResponse;
import vn.finora.report.dto.IncomeExpenseResponse;
import vn.finora.report.service.ReportCalculationService.Bucket;
import vn.finora.report.service.ReportCalculationService.CategoryShare;
import vn.finora.report.service.ReportCalculationService.Totals;

/** Các báo cáo dựng từ thu và chi. Mỗi báo cáo chỉ một truy vấn, nên tổng luôn khớp với từng dòng. */
@Service
@Transactional(readOnly = true)
public class IncomeExpenseReportService {

    private final ReportCalculationService calculations;

    IncomeExpenseReportService(ReportCalculationService calculations) {
        this.calculations = calculations;
    }

    public IncomeExpenseResponse incomeExpense(Long userId, BucketUnit groupBy, ReportFilter filter) {
        List<Bucket> series = calculations.series(userId, groupBy, filter);
        Totals totals = ReportCalculationService.totalsOf(series);
        return new IncomeExpenseResponse(filter.range().from(), filter.range().to(), groupBy, totals.income(), totals.expense(), totals.net(),
                series.stream().map(b -> new IncomeExpenseResponse.Point(b.start(), b.income(), b.expense(), b.net())).toList());
    }

    public CashFlowResponse cashFlow(Long userId, BucketUnit groupBy, ReportFilter filter) {
        List<CashFlowResponse.Point> points = new ArrayList<>();
        BigDecimal cumulative = BigDecimal.ZERO;
        for (Bucket b : calculations.series(userId, groupBy, filter)) {
            cumulative = cumulative.add(b.net());
            points.add(new CashFlowResponse.Point(b.start(), b.income(), b.expense(), b.net(), cumulative));
        }
        return new CashFlowResponse(filter.range().from(), filter.range().to(), groupBy, points);
    }

    /** {@code types} của bộ lọc không có tác dụng: loại đã do {@code type} quyết định. */
    public CategoryReportResponse category(Long userId, CategoryType type, ReportFilter filter) {
        List<CategoryShare> shares = calculations.byCategory(userId, type, filter);
        return new CategoryReportResponse(filter.range().from(), filter.range().to(), type,
                shares.stream().map(CategoryShare::total).reduce(BigDecimal.ZERO, BigDecimal::add),
                shares.stream().map(c -> new CategoryReportResponse.Item(c.categoryId(), c.name(), c.color(), c.icon(), c.status(), c.total(),
                        c.percent(), c.count())).toList());
    }
}
