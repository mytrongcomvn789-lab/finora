package vn.finora.recurring;

import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.ResultActions;
import vn.finora.common.time.AppClock;
import vn.finora.support.Browser;
import vn.finora.support.MutableClock;

/** Thao tác hay dùng khi test giao dịch định kỳ của một người dùng. */
final class RecurringFixtures {

    static final String URL = "/api/v1/recurring-transactions";

    private final Browser browser;
    private final JdbcTemplate jdbc;

    RecurringFixtures(Browser browser, JdbcTemplate jdbc) {
        this.browser = browser;
        this.jdbc = jdbc;
    }

    static void setDate(MutableClock clock, String date) {
        clock.set(LocalDate.parse(date).atTime(LocalTime.of(10, 0)).atZone(AppClock.ZONE).toInstant());
    }

    static <T> T read(ResultActions result, String path) throws Exception {
        return JsonPath.read(result.andReturn().getResponse().getContentAsString(), path);
    }

    static long id(ResultActions result, String path) throws Exception {
        return ((Number) read(result, path)).longValue();
    }

    /** Nội dung quy tắc chi tiền; {@code version} chỉ dùng khi sửa. */
    static String expense(String name, long amount, long wallet, long category, String frequency, String mode, String start, String end, long version) {
        return body(name, "EXPENSE", amount, wallet, null, category, frequency, mode, start, end, version);
    }

    static String body(String name, String type, long amount, Long wallet, Long to, Long category, String frequency, String mode,
            String start, String end, long version) {
        return """
                {"name": "%s", "type": "%s", "amount": "%d", "walletId": %s, "toWalletId": %s, "categoryId": %s, "note": "Ghi chú",
                 "frequency": "%s", "mode": "%s", "startDate": "%s", "endDate": %s, "version": %d}"""
                .formatted(name, type, amount, wallet, to, category, frequency, mode, start, end == null ? null : '"' + end + '"', version);
    }

    long create(String body) throws Exception {
        return id(browser.post(URL, body).andExpect(status().isCreated()), "$.id");
    }

    ResultActions get(long rule) throws Exception {
        return browser.get(URL + "/" + rule).andExpect(status().isOk());
    }

    long version(long rule) throws Exception {
        return id(get(rule), "$.version");
    }

    String nextRunDate(long rule) throws Exception {
        return read(get(rule), "$.nextRunDate");
    }

    String statusOf(long rule) throws Exception {
        return read(get(rule), "$.status");
    }

    ResultActions act(long rule, String action) throws Exception {
        return browser.post(URL + "/" + rule + "/" + action, "{}");
    }

    ResultActions executions(long rule) throws Exception {
        return browser.get(URL + "/" + rule + "/executions?size=100").andExpect(status().isOk());
    }

    long latestExecution(long rule) throws Exception {
        return id(executions(rule), "$.items[0].id");
    }

    /** Các kỳ theo thứ tự ngày, dạng {@code "2026-06-15 COMPLETED"}. */
    List<String> history(long rule) {
        return jdbc.queryForList("""
                SELECT scheduled_date || ' ' || status FROM recurring_execution_logs
                WHERE recurring_transaction_id = ? ORDER BY scheduled_date""", String.class, rule);
    }

    /** Ngày của các giao dịch đã tạo. */
    List<String> transactionDates(long rule) {
        return jdbc.queryForList("SELECT transaction_date::text FROM transactions WHERE recurring_transaction_id = ? ORDER BY transaction_date, id",
                String.class, rule);
    }
}
