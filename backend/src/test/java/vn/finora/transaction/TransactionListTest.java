package vn.finora.transaction;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import vn.finora.support.Browser;
import vn.finora.support.IntegrationTest;
import vn.finora.support.MoneyFixtures;
import vn.finora.support.MutableClock;
import vn.finora.support.TestClock;

@IntegrationTest
class TransactionListTest {

    private static final String URL = "/api/v1/transactions";

    @Autowired
    private MockMvc mvc;

    @Autowired
    private JdbcTemplate jdbc;

    @Autowired
    private MutableClock clock;

    private Browser browser;
    private long bank;
    private long cash;
    private long food;
    private long salary;

    /** Tạo theo thứ tự khác với ngày, để phân biệt sắp xếp theo ngày và theo lúc tạo. */
    @BeforeEach
    void setUp() throws Exception {
        clock.set(TestClock.START);
        MoneyFixtures money = new MoneyFixtures(jdbc);
        browser = Browser.registered(mvc);
        long user = MoneyFixtures.userId(browser);
        bank = money.wallet(user, "BANK", 0);
        cash = money.wallet(user, "CASH", 0);
        food = money.category(user, "Ăn uống", "EXPENSE");
        salary = money.category(user, "Lương", "INCOME");
        create("INCOME", bank, null, salary, 9_000_000, "Lương tháng 5", null, "2026-06-05");
        create("EXPENSE", cash, null, food, 50_000, "Phở", "Giảm 10%", "2026-06-10");
        create("TRANSFER", bank, cash, null, 200_000, "Rút tiền", null, "2026-06-10");
        create("EXPENSE", bank, null, food, 120_000, "Lẩu", "ăn với ĐỒNG nghiệp", "2026-06-01");
        long id = money.adjust(user, cash, -70_000);
        jdbc.update("UPDATE transactions SET title = 'Chỉnh' WHERE id = ?", id); // ngày 2026-06-01
        browser.delete(URL + "/" + create("EXPENSE", bank, null, food, 1, "Đã xoá", null, "2026-06-10")).andExpect(status().isOk());
    }

    private long create(String type, long wallet, Long to, Long category, long amount, String title, String note, String date) throws Exception {
        String json = """
                {"clientRequestId": "%s", "type": "%s", "walletId": %d, "toWalletId": %s, "categoryId": %s, "amount": "%d",
                 "title": "%s", "note": %s, "transactionDate": "%s"}""".formatted(UUID.randomUUID(), type, wallet, to, category, amount, title,
                note == null ? null : "\"" + note + "\"", date);
        return ((Number) JsonPath.read(browser.post(URL, json).andExpect(status().isCreated()).andReturn().getResponse().getContentAsString(),
                "$.id")).longValue();
    }

    private String titles(String query) throws Exception {
        String filled = query.replace("BANK", "" + bank).replace("CASH", "" + cash).replace("FOOD", "" + food).replace("SALARY", "" + salary);
        String json = browser.get(URL + "?" + filled).andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        return String.join(", ", JsonPath.<List<String>>read(json, "$.items[*].title"));
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', quoteCharacter = '`', value = {
            "x= | Rút tiền, Phở, Lương tháng 5, Chỉnh, Lẩu",
            "from=2026-06-05&to=2026-06-10 | Rút tiền, Phở, Lương tháng 5",
            "to=2026-06-01 | Chỉnh, Lẩu",
            "type=INCOME&type=EXPENSE | Phở, Lương tháng 5, Lẩu",
            "type=TRANSFER | Rút tiền",
            "walletId=CASH | Rút tiền, Phở, Chỉnh",
            "walletId=BANK&type=EXPENSE | Lẩu",
            "categoryId=FOOD&categoryId=SALARY | Phở, Lương tháng 5, Lẩu",
            "minAmount=70000&maxAmount=200000.00 | Rút tiền, Chỉnh, Lẩu",
            "q=phở | Phở",
            "q=đồng nghiệp | Lẩu",
            "q=10% | Phở",
            "q=% | Phở",
            "q=_ | ``",
            "q=xoá | ``",
            "sort=amount,desc | Lương tháng 5, Rút tiền, Lẩu, Phở, Chỉnh",
            "sort=createdAt,asc | Lương tháng 5, Phở, Rút tiền, Lẩu, Chỉnh",
            "sort=transactionDate,asc&sort=amount,asc | Chỉnh, Lẩu, Lương tháng 5, Phở, Rút tiền"})
    void filtersAndSorts(String query, String expected) throws Exception {
        assertThat(titles(query)).isEqualTo(expected);
    }

    @Test
    void pagesDoNotOverlap() throws Exception {
        assertThat(titles("size=2")).isEqualTo("Rút tiền, Phở");
        assertThat(titles("size=2&page=2")).isEqualTo("Lẩu");
        assertThat(titles("size=2&page=9")).isEmpty();
        browser.get(URL + "?size=2&page=1").andExpect(jsonPath("$.page").value(1)).andExpect(jsonPath("$.size").value(2))
                .andExpect(jsonPath("$.totalElements").value(5)).andExpect(jsonPath("$.totalPages").value(3))
                .andExpect(jsonPath("$.items[0].category.name").value("Lương")).andExpect(jsonPath("$.items[0].wallet.name").value("Ví BANK"));
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', value = {
            "from=2026-06-02&to=2026-06-01 | to",
            "from=02/06/2026 | from",
            "minAmount=2&maxAmount=1 | maxAmount",
            "minAmount=1.5 | minAmount",
            "maxAmount=1e3 | maxAmount",
            "type=GIFT | type",
            "size=101 | size",
            "page=-1 | page",
            "page=2147483647 | page",
            "from=-9999-12-31 | from",
            "to=0000-12-31 | to",
            "sort=note,asc | sort",
            "sort=userId | sort"})
    void invalidParametersAreNamed(String query, String field) throws Exception {
        browser.get(URL + "?" + query).andExpect(status().isBadRequest()).andExpect(jsonPath("$.code").value("VALIDATION_FAILED"))
                .andExpect(jsonPath("$.errors[0].field").value(field));
    }

    @Test
    void otherUsersSeeNothing() throws Exception {
        Browser stranger = Browser.registered(mvc);
        for (String query : List.of("", "?walletId=" + bank, "?categoryId=" + food, "?q=phở")) {
            stranger.get(URL + query).andExpect(status().isOk()).andExpect(jsonPath("$.totalElements").value(0));
        }
    }
}
