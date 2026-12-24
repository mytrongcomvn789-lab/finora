package vn.finora.auth;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.request;

import com.jayway.jsonpath.JsonPath;
import jakarta.servlet.http.Cookie;
import java.lang.reflect.Parameter;
import java.lang.reflect.RecordComponent;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.UUID;
import java.util.stream.Collectors;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.servlet.mvc.method.annotation.RequestMappingHandlerMapping;
import vn.finora.recurring.service.RecurringScheduler;
import vn.finora.support.Browser;
import vn.finora.support.IntegrationTest;
import vn.finora.support.MoneyFixtures;
import vn.finora.support.MutableClock;
import vn.finora.support.TestClock;

/**
 * Quét bảo mật trên mọi endpoint của ứng dụng. Danh sách endpoint lấy từ Spring MVC, nên thêm endpoint có id trong
 * đường dẫn hay trường {@code ...Id} trong body mà quên khai báo ở đây thì test hỏng.
 */
@IntegrationTest
class EndpointSweepTest {

    private static final String API = "/api/v1";
    private static final Set<String> PUBLIC = Set.of("GET /auth/csrf", "POST /auth/register", "POST /auth/login",
            "POST /auth/forgot-password", "POST /auth/reset-password");

    @Autowired
    private MockMvc mvc;
    @Autowired
    private RequestMappingHandlerMapping requestMappingHandlerMapping;
    @Autowired
    private JdbcTemplate jdbc;
    @Autowired
    private MutableClock clock;
    @Autowired
    private RecurringScheduler scheduler;

    @BeforeEach
    void setClock() {
        clock.set(Instant.parse("2026-06-15T03:00:00Z"));
    }

    @AfterEach
    void restoreClock() {
        clock.set(TestClock.START);
    }

    /** Dạng {@code "PUT /wallets/{id}"}, kèm kiểu của body (null nếu không có). */
    private Map<String, Class<?>> endpoints() {
        Map<String, Class<?>> found = new TreeMap<>();
        requestMappingHandlerMapping.getHandlerMethods().forEach((info, handler) -> {
            Class<?> body = null;
            for (Parameter parameter : handler.getMethod().getParameters()) {
                body = parameter.isAnnotationPresent(RequestBody.class) ? parameter.getType() : body;
            }
            for (String path : info.getPatternValues()) {
                for (var method : info.getMethodsCondition().getMethods()) {
                    if (path.startsWith(API)) {
                        found.put(method + " " + path.substring(API.length()), body);
                    }
                }
            }
        });
        assertThat(found).hasSizeGreaterThan(50);
        return found;
    }

    private static MockHttpServletRequestBuilder call(String endpoint) {
        String[] parts = endpoint.split(" ");
        return request(HttpMethod.valueOf(parts[0]), API + parts[1].replaceAll("\\{\\w+}", "1"))
                .contentType(MediaType.APPLICATION_JSON).content("{}");
    }

    private MockHttpServletResponse send(MockHttpServletRequestBuilder request) throws Exception {
        return mvc.perform(request).andReturn().getResponse();
    }

    /** T-AUTH-4: có CSRF hợp lệ nhưng không có phiên. */
    @Test
    void everyPrivateEndpointNeedsASession() throws Exception {
        Cookie csrf = new Browser(mvc).cookie("XSRF-TOKEN");
        List<String> open = new ArrayList<>();
        for (String endpoint : endpoints().keySet()) {
            if (!PUBLIC.contains(endpoint)
                    && send(call(endpoint).cookie(csrf).header("X-XSRF-TOKEN", csrf.getValue())).getStatus() != 401) {
                open.add(endpoint);
            }
        }
        assertThat(open).isEmpty();
        assertThat(endpoints()).containsKeys(PUBLIC.toArray(String[]::new));
    }

    /** T-AUTH-4: đã đăng nhập nhưng thiếu header CSRF, như khi trang web khác gửi form hộ. */
    @Test
    void everyWriteNeedsACsrfToken() throws Exception {
        Browser browser = Browser.registered(mvc);
        List<String> open = new ArrayList<>();
        for (String endpoint : endpoints().keySet()) {
            if (endpoint.startsWith("GET ")) {
                continue;
            }
            MockHttpServletResponse response = send(call(endpoint).cookie(browser.cookie("FINORA_SESSION"), browser.cookie("XSRF-TOKEN")));
            if (response.getStatus() != 403 || !response.getContentAsString().contains("CSRF_INVALID")) {
                open.add(endpoint);
            }
        }
        assertThat(open).isEmpty();
        assertThat(browser.get(API + "/auth/me").andReturn().getResponse().getStatus()).isEqualTo(200);
    }

    @Test
    void responsesAreNeitherCachedNorSniffedNorFramed() throws Exception {
        MockHttpServletResponse response = Browser.registered(mvc).get(API + "/auth/me").andReturn().getResponse();
        assertThat(response.getHeader("Cache-Control")).contains("no-store");
        assertThat(response.getHeader("X-Content-Type-Options")).isEqualTo("nosniff");
        assertThat(response.getHeader("X-Frame-Options")).isEqualTo("DENY");
    }

    /** Một người dùng có đủ mọi loại dữ liệu. */
    private final class Person {
        final Browser browser = Browser.registered(mvc);
        final long userId = MoneyFixtures.userId(browser);
        final long wallet = create("/wallets", """
                {"name": "Tiền mặt", "type": "CASH", "initialBalance": "5000000"}""");
        final long bank = create("/wallets", """
                {"name": "Ngân hàng", "type": "BANK", "initialBalance": "5000000"}""");
        final long spareSavings = create("/wallets", """
                {"name": "Sổ tiết kiệm", "type": "SAVINGS"}""");
        final long category = new MoneyFixtures(jdbc).category(userId, "Ăn uống", "EXPENSE");
        final long transaction = create("/transactions", newTransaction("EXPENSE", wallet, null, category));
        final long budget = create("/budgets", budget(category));
        final long goal = create("/savings-goals", goal(null));
        final long rule = create("/recurring-transactions", rule("EXPENSE", wallet, null, category));
        final long execution;
        final long notification;

        Person() throws Exception {
            assertThat(status("POST", "/savings-goals/" + goal + "/contributions", contribution("sourceWalletId", wallet))).isEqualTo(201);
            scheduler.run();
            execution = jdbc.queryForObject("SELECT id FROM recurring_execution_logs WHERE recurring_transaction_id = ?", Long.class, rule);
            notification = jdbc.queryForObject("""
                    INSERT INTO notifications (user_id, type, title, body) VALUES (?, 'BUDGET_EXCEEDED', 'Riêng tư', 'Riêng tư')
                    RETURNING id""", Long.class, userId);
        }

        private long create(String path, String body) throws Exception {
            MockHttpServletResponse response = browser.post(API + path, body).andReturn().getResponse();
            assertThat(response.getStatus()).as(path + ": " + response.getContentAsString()).isEqualTo(201);
            return ((Number) JsonPath.read(response.getContentAsString(), "$.id")).longValue();
        }

        int status(String method, String path, String body) throws Exception {
            ResultActions result = switch (method) {
                case "GET" -> browser.get(API + path);
                case "POST" -> browser.post(API + path, body);
                case "PUT" -> browser.put(API + path, body);
                case "PATCH" -> browser.patch(API + path);
                default -> browser.delete(API + path);
            };
            return result.andReturn().getResponse().getStatus();
        }

        /** Toàn bộ dữ liệu của người này trong database. */
        Map<String, String> snapshot() {
            List<String> tables = jdbc.queryForList("""
                    SELECT table_name FROM information_schema.columns
                    WHERE table_schema = current_schema() AND column_name = 'user_id'""", String.class);
            assertThat(tables).contains("wallets", "transactions", "ledger_entries", "goal_contributions", "recurring_execution_logs");
            return tables.stream().collect(Collectors.toMap(t -> t, t -> jdbc.queryForObject(
                    "SELECT COALESCE(string_agg(x::text, '\n' ORDER BY x::text), '') FROM " + t + " x WHERE user_id = ?", String.class, userId)));
        }
    }

    private static String newTransaction(String type, long wallet, Long toWallet, Long category) {
        return """
                {"clientRequestId": "%s", "version": 0, "type": "%s", "walletId": %d, "toWalletId": %s, "categoryId": %s,
                 "amount": "1000", "title": "Riêng tư", "transactionDate": "2026-06-10"}"""
                .formatted(UUID.randomUUID(), type, wallet, toWallet, category);
    }

    private static String budget(Long category) {
        return """
                {"name": "Riêng tư", "categoryId": %s, "amount": "1000000", "period": "MONTHLY", "startDate": "2026-06-01", "version": 0}"""
                .formatted(category);
    }

    private static String goal(Long wallet) {
        return """
                {"name": "Riêng tư", "targetAmount": "9000000", "startDate": "2026-06-01", "walletId": %s, "version": 0}""".formatted(wallet);
    }

    private static String rule(String type, long wallet, Long toWallet, Long category) {
        return """
                {"name": "Riêng tư", "type": "%s", "amount": "1000", "walletId": %d, "toWalletId": %s, "categoryId": %s,
                 "frequency": "MONTHLY", "mode": "CONFIRM", "startDate": "2026-06-15", "version": 0}""".formatted(type, wallet, toWallet, category);
    }

    /** Bộ lập lịch đã cập nhật quy tắc một lần. */
    private static String afterFirstRun(String rule) {
        return rule.replace("\"version\": 0", "\"version\": 1");
    }

    private static String contribution(String walletField, long wallet) {
        return """
                {"clientRequestId": "%s", "%s": %d, "amount": "1000", "contributionDate": "2026-06-10"}"""
                .formatted(UUID.randomUUID(), walletField, wallet);
    }

    private static String settings(long wallet) {
        return """
                {"theme": "SYSTEM", "dateFormat": "DD_MM_YYYY", "numberFormat": "DOT_GROUPING", "defaultWalletId": %d,
                 "notifications": {"BUDGET": true, "GOAL": true, "RECURRING": true}}""".formatted(wallet);
    }

    /** Endpoint, id của A trong đường dẫn, và nội dung hợp lệ theo dữ liệu của người gọi. */
    private record Target(String endpoint, List<Long> ids, String body) {
        String path() {
            String path = endpoint.split(" ")[1];
            for (Long id : ids) {
                path = path.replaceFirst("\\{\\w+}", id.toString());
            }
            return path;
        }

        String method() {
            return endpoint.split(" ")[0];
        }
    }

    private static Target target(String endpoint, String body, Long... ids) {
        return new Target(endpoint, List.of(ids), body);
    }

    private static List<Target> targets(Person a, Person b) {
        String categoryBody = """
                {"name": "Chiếm", "type": "EXPENSE", "icon": "utensils", "color": "#6366F1"}""";
        String walletBody = """
                {"name": "Chiếm", "type": "CASH", "initialBalance": "1", "version": 0}""";
        String adjustment = """
                {"clientRequestId": "%s", "actualBalance": "1"}""".formatted(UUID.randomUUID());
        return List.of(
                target("GET /wallets/{id}", null, a.wallet),
                target("PUT /wallets/{id}", walletBody, a.wallet),
                target("DELETE /wallets/{id}", null, a.wallet),
                target("POST /wallets/{id}/archive", null, a.wallet),
                target("POST /wallets/{id}/unarchive", null, a.wallet),
                target("POST /wallets/{walletId}/adjustments", adjustment, a.wallet),
                target("GET /categories/{id}", null, a.category),
                target("PUT /categories/{id}", categoryBody, a.category),
                target("DELETE /categories/{id}", null, a.category),
                target("POST /categories/{id}/archive", null, a.category),
                target("POST /categories/{id}/unarchive", null, a.category),
                target("GET /transactions/{id}", null, a.transaction),
                target("PUT /transactions/{id}", newTransaction("EXPENSE", b.wallet, null, b.category), a.transaction),
                target("DELETE /transactions/{id}", null, a.transaction),
                target("POST /transactions/{id}/restore", null, a.transaction),
                target("GET /budgets/{id}", null, a.budget),
                target("PUT /budgets/{id}", budget(b.category), a.budget),
                target("DELETE /budgets/{id}", null, a.budget),
                target("GET /savings-goals/{id}", null, a.goal),
                target("PUT /savings-goals/{id}", goal(null), a.goal),
                target("DELETE /savings-goals/{id}", null, a.goal),
                target("POST /savings-goals/{id}/complete", null, a.goal),
                target("GET /savings-goals/{id}/contributions", null, a.goal),
                target("POST /savings-goals/{id}/contributions", contribution("sourceWalletId", b.wallet), a.goal),
                target("POST /savings-goals/{id}/withdrawals", contribution("destinationWalletId", b.wallet), a.goal),
                target("GET /recurring-transactions/{id}", null, a.rule),
                target("PUT /recurring-transactions/{id}", rule("EXPENSE", b.wallet, null, b.category), a.rule),
                target("DELETE /recurring-transactions/{id}", null, a.rule),
                target("POST /recurring-transactions/{id}/pause", null, a.rule),
                target("POST /recurring-transactions/{id}/resume", null, a.rule),
                target("POST /recurring-transactions/{id}/skip-next", null, a.rule),
                target("GET /recurring-transactions/{id}/executions", null, a.rule),
                target("POST /recurring-transactions/{id}/executions/{executionId}/confirm", "{}", a.rule, a.execution),
                target("POST /recurring-transactions/{id}/executions/{executionId}/skip", null, a.rule, a.execution),
                // Quy tắc của mình nhưng kỳ của người khác
                target("POST /recurring-transactions/{id}/executions/{executionId}/confirm", "{}", b.rule, a.execution),
                target("POST /recurring-transactions/{id}/executions/{executionId}/skip", null, b.rule, a.execution),
                target("PATCH /notifications/{id}/read", null, a.notification));
    }

    /** T-AUTH-5: id của người khác trong đường dẫn. */
    @Test
    void idsOfOtherUsersAreNotFoundOnEveryEndpoint() throws Exception {
        Person a = new Person();
        Person b = new Person();
        List<Target> targets = targets(a, b);
        Set<String> withId = endpoints().keySet().stream().filter(e -> e.contains("{")).collect(Collectors.toSet());
        assertThat(targets.stream().map(Target::endpoint).collect(Collectors.toSet())).isEqualTo(withId);

        Map<String, String> before = a.snapshot();
        List<String> leaks = new ArrayList<>();
        for (Target target : targets) {
            int status = b.status(target.method(), target.path(), target.body());
            if (status != 404) {
                leaks.add(target.endpoint() + " → " + status);
            }
        }
        assertThat(leaks).isEmpty();
        assertThat(a.snapshot()).isEqualTo(before);

        // Chính chủ mở được, tức là 404 ở trên không phải do id sai
        for (Target target : targets) {
            if (target.method().equals("GET")) {
                assertThat(a.status("GET", target.path(), null)).as(target.endpoint()).isEqualTo(200);
            }
        }
    }

    /** T-AUTH-5: id của người khác trong nội dung gửi lên. */
    @Test
    void idsOfOtherUsersAreRejectedInEveryBody() throws Exception {
        Person a = new Person();
        Person b = new Person();
        String transaction = "/transactions/" + b.transaction;
        String rule = "/recurring-transactions/" + b.rule;
        String goal = "/savings-goals/" + b.goal;
        List<String[]> attempts = List.of(
                new String[] {"CreateTransactionRequest.walletId", "POST", "/transactions", newTransaction("EXPENSE", a.wallet, null, b.category)},
                new String[] {"CreateTransactionRequest.toWalletId", "POST", "/transactions", newTransaction("TRANSFER", b.wallet, a.wallet, null)},
                new String[] {"CreateTransactionRequest.walletId", "POST", "/transactions", newTransaction("TRANSFER", a.wallet, b.wallet, null)},
                new String[] {"CreateTransactionRequest.categoryId", "POST", "/transactions", newTransaction("EXPENSE", b.wallet, null, a.category)},
                new String[] {"UpdateTransactionRequest.walletId", "PUT", transaction, newTransaction("EXPENSE", a.wallet, null, b.category)},
                new String[] {"UpdateTransactionRequest.toWalletId", "PUT", transaction, newTransaction("TRANSFER", b.wallet, a.wallet, null)},
                new String[] {"UpdateTransactionRequest.categoryId", "PUT", transaction, newTransaction("EXPENSE", b.wallet, null, a.category)},
                new String[] {"CreateBudgetRequest.categoryId", "POST", "/budgets", budget(a.category)},
                new String[] {"UpdateBudgetRequest.categoryId", "PUT", "/budgets/" + b.budget, budget(a.category)},
                new String[] {"CreateSavingsGoalRequest.walletId", "POST", "/savings-goals", goal(a.spareSavings)},
                new String[] {"CreateContributionRequest.sourceWalletId", "POST", goal + "/contributions", contribution("sourceWalletId", a.wallet)},
                new String[] {"CreateWithdrawalRequest.destinationWalletId", "POST", goal + "/withdrawals", contribution("destinationWalletId", a.wallet)},
                new String[] {"CreateRecurringTransactionRequest.walletId", "POST", "/recurring-transactions", rule("EXPENSE", a.wallet, null, b.category)},
                new String[] {"CreateRecurringTransactionRequest.toWalletId", "POST", "/recurring-transactions", rule("TRANSFER", b.wallet, a.wallet, null)},
                new String[] {"CreateRecurringTransactionRequest.categoryId", "POST", "/recurring-transactions", rule("EXPENSE", b.wallet, null, a.category)},
                new String[] {"UpdateRecurringTransactionRequest.walletId", "PUT", rule, afterFirstRun(rule("EXPENSE", a.wallet, null, b.category))},
                new String[] {"UpdateRecurringTransactionRequest.toWalletId", "PUT", rule, afterFirstRun(rule("TRANSFER", b.wallet, a.wallet, null))},
                new String[] {"UpdateRecurringTransactionRequest.categoryId", "PUT", rule, afterFirstRun(rule("EXPENSE", b.wallet, null, a.category))},
                new String[] {"UpdateSettingsRequest.defaultWalletId", "PUT", "/settings", settings(a.wallet)});
        assertThat(attempts.stream().map(x -> x[0]).collect(Collectors.toSet())).isEqualTo(referencesInBodies());

        Map<String, String> before = a.snapshot();
        Map<String, String> own = b.snapshot();
        List<String> leaks = new ArrayList<>();
        for (String[] attempt : attempts) {
            int status = b.status(attempt[1], attempt[2], attempt[3]);
            if (status != 404) {
                leaks.add(attempt[0] + " → " + status);
            }
        }
        assertThat(leaks).isEmpty();
        assertThat(a.snapshot()).isEqualTo(before);
        assertThat(b.snapshot()).isEqualTo(own);

        // Cùng nội dung nhưng với ví của mình thì được, tức là 404 ở trên không phải do nội dung sai
        assertThat(b.status("POST", "/savings-goals", goal(b.spareSavings))).isEqualTo(201);
        assertThat(b.status("PUT", "/settings", settings(b.wallet))).isEqualTo(200);
        assertThat(b.status("PUT", transaction, newTransaction("TRANSFER", b.wallet, b.bank, null))).isEqualTo(200);
        assertThat(b.status("PUT", rule, afterFirstRun(rule("TRANSFER", b.wallet, b.bank, null)))).isEqualTo(200);
    }

    /** Mọi trường {@code Long ...Id} trong các body, dạng {@code "CreateBudgetRequest.categoryId"}. */
    private Set<String> referencesInBodies() {
        Set<String> found = new TreeSet<>();
        for (Class<?> body : endpoints().values()) {
            if (body == null) {
                continue;
            }
            for (RecordComponent component : body.getRecordComponents()) {
                if (component.getType() == Long.class && component.getName().endsWith("Id")) {
                    found.add(body.getSimpleName() + "." + component.getName());
                }
            }
        }
        return found;
    }

    /** Người dùng lấy từ phiên; {@code userId} gửi kèm không có tác dụng. */
    @Test
    void userIdInTheRequestIsIgnored() throws Exception {
        Person a = new Person();
        Browser b = Browser.registered(mvc);
        Map<String, String> before = a.snapshot();
        b.post(API + "/wallets", """
                {"name": "Của B", "type": "CASH", "initialBalance": "1", "userId": %d, "id": %d}""".formatted(a.userId, a.wallet));
        assertThat(a.snapshot()).isEqualTo(before);
        for (String path : new String[] {"/wallets", "/transactions", "/budgets", "/savings-goals", "/recurring-transactions", "/notifications",
                "/reports/overview"}) {
            String json = b.get(API + path + "?userId=" + a.userId).andReturn().getResponse().getContentAsString();
            assertThat(json).as(path).isNotBlank().doesNotContain("Riêng tư", "Tiền mặt");
        }
    }
}
