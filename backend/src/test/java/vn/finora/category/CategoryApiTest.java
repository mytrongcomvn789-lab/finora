package vn.finora.category;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.nullValue;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import vn.finora.support.Browser;
import vn.finora.support.IntegrationTest;
import vn.finora.support.MoneyFixtures;
import vn.finora.support.MutableClock;
import vn.finora.support.TestClock;

@IntegrationTest
class CategoryApiTest {

    private static final String URL = "/api/v1/categories";

    @Autowired
    private MockMvc mvc;

    @Autowired
    private JdbcTemplate jdbc;

    @Autowired
    private MutableClock clock;

    private MoneyFixtures money;
    private Browser browser;
    private long user;

    @BeforeEach
    void setUp() throws Exception {
        clock.set(TestClock.START);
        money = new MoneyFixtures(jdbc);
        browser = Browser.registered(mvc);
        user = MoneyFixtures.userId(browser);
    }

    private static String body(String name, String type) {
        return """
                {"name": "%s", "type": "%s", "icon": "coffee", "color": "#a1b2c3"}""".formatted(name, type);
    }

    private static long id(ResultActions result) throws Exception {
        return ((Number) JsonPath.read(result.andReturn().getResponse().getContentAsString(), "$.id")).longValue();
    }

    private long create(String name, String type) throws Exception {
        return id(browser.post(URL, body(name, type)).andExpect(status().isCreated()));
    }

    /** Ghi rồi xoá mềm một khoản chi: hoàn tác vẫn cần danh mục. */
    private void useThenDelete(long category) throws Exception {
        long transaction = id(browser.post("/api/v1/transactions", """
                {"clientRequestId": "%s", "type": "EXPENSE", "walletId": %d, "categoryId": %d, "amount": "1000", "transactionDate": "2026-06-15"}"""
                .formatted(UUID.randomUUID(), money.wallet(user, "CASH", 0), category)).andExpect(status().isCreated()));
        browser.delete("/api/v1/transactions/" + transaction).andExpect(status().isOk());
    }

    private static void expectError(ResultActions result, int status, String code) throws Exception {
        result.andExpect(status().is(status)).andExpect(jsonPath("$.code").value(code));
    }

    @Test
    void defaultsAreListedByNameWithOtherLast() throws Exception {
        create("Cà phê", "EXPENSE");
        String json = browser.get(URL + "?type=EXPENSE").andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        assertThat(JsonPath.<List<String>>read(json, "$[*].name")).containsExactly("Ăn uống", "Cà phê", "Chăm sóc cá nhân", "Di chuyển",
                "Giải trí", "Giáo dục", "Hoá đơn và tiện ích", "Mua sắm", "Nhà ở", "Sức khoẻ", "Khác");
        browser.get(URL).andExpect(jsonPath("$.length()").value(18)).andExpect(jsonPath("$[0].type").value("EXPENSE"))
                .andExpect(jsonPath("$[17].name").value("Khác")).andExpect(jsonPath("$[17].isSystem").value(true));
    }

    @Test
    void categoryCanBeCreatedEditedAndDeleted() throws Exception {
        long id = id(browser.post(URL, body(" Cà phê ", "EXPENSE")).andExpect(status().isCreated())
                .andExpect(jsonPath("$.name").value("Cà phê")).andExpect(jsonPath("$.color").value("#A1B2C3"))
                .andExpect(jsonPath("$.description").value(nullValue())).andExpect(jsonPath("$.isDefault").value(false))
                .andExpect(jsonPath("$.isSystem").value(false)).andExpect(jsonPath("$.status").value("ACTIVE")));
        browser.put(URL + "/" + id, body("Bán cà phê", "INCOME")).andExpect(status().isOk());
        browser.get(URL + "/" + id).andExpect(jsonPath("$.name").value("Bán cà phê")).andExpect(jsonPath("$.type").value("INCOME"));
        browser.delete(URL + "/" + id).andExpect(status().isNoContent());
        expectError(browser.get(URL + "/" + id), 404, "NOT_FOUND");
    }

    @Test
    void nameIsUniquePerTypeIgnoringCase() throws Exception {
        expectError(browser.post(URL, body("ĂN UỐNG", "EXPENSE")), 409, "CATEGORY_NAME_DUPLICATE");
        long id = create("Ăn uống", "INCOME");
        expectError(browser.put(URL + "/" + id, body("lương", "INCOME")), 409, "CATEGORY_NAME_DUPLICATE");
        browser.put(URL + "/" + id, body("ăn uống", "INCOME")).andExpect(status().isOk());
    }

    @Test
    void usedCategoryKeepsItsTypeAndCannotBeDeleted() throws Exception {
        long id = create("Cà phê", "EXPENSE");
        useThenDelete(id);
        expectError(browser.delete(URL + "/" + id), 409, "CATEGORY_HAS_TRANSACTIONS");
        expectError(browser.put(URL + "/" + id, body("Cà phê", "INCOME")), 409, "CATEGORY_TYPE_CHANGE_NOT_ALLOWED");
        browser.put(URL + "/" + id, body("Trà sữa", "EXPENSE")).andExpect(status().isOk());
    }

    @Test
    void otherCategoryIsLockedExceptForItsLooks() throws Exception {
        String path = URL + "/" + money.category(user, "Khác", "EXPENSE");
        expectError(browser.delete(path), 409, "CATEGORY_SYSTEM_LOCKED");
        expectError(browser.post(path + "/archive", null), 409, "CATEGORY_SYSTEM_LOCKED");
        expectError(browser.put(path, body("Khác", "INCOME")), 409, "CATEGORY_TYPE_CHANGE_NOT_ALLOWED");
        browser.put(path, body("Linh tinh", "EXPENSE")).andExpect(status().isOk()).andExpect(jsonPath("$.isSystem").value(true));
    }

    @Test
    void archivedCategoryLeavesTheDefaultList() throws Exception {
        long id = create("Cà phê", "EXPENSE");
        for (int i = 0; i < 2; i++) {
            browser.post(URL + "/" + id + "/archive", null).andExpect(status().isOk()).andExpect(jsonPath("$.status").value("ARCHIVED"));
        }
        browser.get(URL).andExpect(jsonPath("$.length()").value(17));
        browser.get(URL + "?status=ARCHIVED").andExpect(jsonPath("$.length()").value(1)).andExpect(jsonPath("$[0].id").value(id));
        browser.get(URL + "?status=ALL").andExpect(jsonPath("$.length()").value(18));
        browser.post(URL + "/" + id + "/unarchive", null).andExpect(status().isOk()).andExpect(jsonPath("$.status").value("ACTIVE"));
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', value = {
            "\"Cà phê\" | \" \" | name",
            "\"EXPENSE\" | \"TRANSFER\" | type",
            "\"coffee\" | \"skull\" | icon",
            "\"coffee\" | null | icon",
            "\"#a1b2c3\" | \"red\" | color"})
    void invalidInputNamesTheField(String original, String replacement, String field) throws Exception {
        browser.post(URL, body("Cà phê", "EXPENSE").replace(original, replacement)).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.length()").value(1)).andExpect(jsonPath("$.errors[0].field").value(field));
    }

    /** Mọi icon của bộ mặc định phải nằm trong danh sách cho phép, nếu không người dùng không lưu lại được. */
    @Test
    void everyDefaultCategoryCanBeSavedAgain() throws Exception {
        String json = browser.get(URL).andReturn().getResponse().getContentAsString();
        for (var category : JsonPath.<List<Map<String, Object>>>read(json, "$")) {
            browser.put(URL + "/" + category.get("id"), """
                    {"name": "%s", "type": "%s", "icon": "%s", "color": "%s"}""".formatted(
                    category.get("name"), category.get("type"), category.get("icon"), category.get("color"))).andExpect(status().isOk());
        }
    }

    @Test
    void otherUsersCategoryIsInvisible() throws Exception {
        String path = URL + "/" + create("Cà phê", "EXPENSE");
        Browser stranger = Browser.registered(mvc);
        expectError(stranger.get(path), 404, "NOT_FOUND");
        expectError(stranger.put(path, body("X", "EXPENSE")), 404, "NOT_FOUND");
        expectError(stranger.delete(path), 404, "NOT_FOUND");
        expectError(stranger.post(path + "/archive", null), 404, "NOT_FOUND");
        expectError(stranger.post(path + "/unarchive", null), 404, "NOT_FOUND");
        browser.get(path).andExpect(jsonPath("$.name").value("Cà phê")).andExpect(jsonPath("$.status").value("ACTIVE"));
    }
}
