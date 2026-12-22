package vn.finora.settings;

import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.json.JsonCompareMode;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import vn.finora.support.Browser;
import vn.finora.support.IntegrationTest;

@IntegrationTest
class SettingsApiTest {

    private static final String DEFAULTS = """
            {"theme": "SYSTEM", "dateFormat": "DD_MM_YYYY", "numberFormat": "DOT_GROUPING", "defaultWalletId": null,
             "notifications": {"BUDGET": true, "GOAL": true, "RECURRING": true, "ACCOUNT": true},
             "budgetWarningThreshold": "80.00", "budgetExceededThreshold": "100.00",
             "currency": "VND", "language": "vi", "timeZone": "Asia/Ho_Chi_Minh"}""";

    @Autowired
    private MockMvc mvc;

    @Autowired
    private JdbcTemplate jdbc;

    private Browser browser;

    @BeforeEach
    void register() throws Exception {
        browser = Browser.registered(mvc);
    }

    private static ResultActions save(Browser browser, Object walletId) throws Exception {
        return browser.put("/api/v1/settings", """
                {"theme": "DARK", "dateFormat": "YYYY_MM_DD", "numberFormat": "COMMA_GROUPING", "defaultWalletId": %s,
                 "notifications": {"BUDGET": false, "GOAL": true, "RECURRING": false, "ACCOUNT": false},
                 "currency": "USD", "budgetWarningThreshold": "10.00"}""".formatted(walletId));
    }

    private long wallet(Browser owner, String status) throws Exception {
        int userId = JsonPath.read(owner.get("/api/v1/auth/me").andReturn().getResponse().getContentAsString(), "$.id");
        return jdbc.queryForObject("""
                INSERT INTO wallets (user_id, name, type, status, archived_at)
                VALUES (?, 'Ví', 'CASH', ?, CASE WHEN ? = 'ARCHIVED' THEN now() END) RETURNING id""", Long.class, userId, status, status);
    }

    @Test
    void newAccountHasDefaults() throws Exception {
        browser.get("/api/v1/settings").andExpect(status().isOk()).andExpect(content().json(DEFAULTS, JsonCompareMode.STRICT));
    }

    @Test
    void savesEditableFieldsAndIgnoresReadOnlyOnes() throws Exception {
        Browser other = Browser.registered(mvc);
        String expected = """
                {"theme": "DARK", "dateFormat": "YYYY_MM_DD", "numberFormat": "COMMA_GROUPING", "defaultWalletId": null,
                 "notifications": {"BUDGET": false, "GOAL": true, "RECURRING": false, "ACCOUNT": true},
                 "budgetWarningThreshold": "80.00", "budgetExceededThreshold": "100.00",
                 "currency": "VND", "language": "vi", "timeZone": "Asia/Ho_Chi_Minh"}""";
        save(browser, null).andExpect(status().isOk()).andExpect(content().json(expected, JsonCompareMode.STRICT));
        browser.get("/api/v1/settings").andExpect(content().json(expected, JsonCompareMode.STRICT));
        other.get("/api/v1/settings").andExpect(content().json(DEFAULTS, JsonCompareMode.STRICT));
    }

    @Test
    void defaultWalletMustBeAnActiveWalletOfTheUser() throws Exception {
        long mine = wallet(browser, "ACTIVE");
        save(browser, mine).andExpect(status().isOk()).andExpect(jsonPath("$.defaultWalletId").value(mine));
        save(browser, wallet(browser, "ARCHIVED")).andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.code").value("WALLET_ARCHIVED"));
        save(browser, wallet(Browser.registered(mvc), "ACTIVE")).andExpect(status().isNotFound());
        browser.get("/api/v1/settings").andExpect(jsonPath("$.defaultWalletId").value(mine));
        save(browser, null).andExpect(jsonPath("$.defaultWalletId").isEmpty());
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', value = {
            "\"theme\": \"DARK\" | \"theme\": \"PINK\" | theme",
            "\"theme\": \"DARK\" | \"theme\": null | theme",
            "\"GOAL\": true | \"GOAL\": null | notifications.goal"})
    void invalidValuesNameTheField(String original, String replacement, String field) throws Exception {
        String valid = """
                {"theme": "DARK", "dateFormat": "DD_MM_YYYY", "numberFormat": "DOT_GROUPING",
                 "notifications": {"BUDGET": true, "GOAL": true, "RECURRING": true}}""";
        browser.put("/api/v1/settings", valid.replace(original, replacement)).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.length()").value(1)).andExpect(jsonPath("$.errors[0].field").value(field));
    }
}
