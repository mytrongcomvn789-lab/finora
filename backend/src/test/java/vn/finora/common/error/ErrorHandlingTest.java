package vn.finora.common.error;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.matchesPattern;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import jakarta.servlet.RequestDispatcher;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.slf4j.MDC;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.security.autoconfigure.web.servlet.SecurityFilterAutoConfiguration;
import org.springframework.boot.security.autoconfigure.web.servlet.ServletWebSecurityAutoConfiguration;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import vn.finora.common.web.PageResponse;
import vn.finora.common.web.TraceIdFilter;

@WebMvcTest(controllers = {ErrorHandlingTest.ProbeController.class, FallbackErrorController.class},
        excludeAutoConfiguration = {ServletWebSecurityAutoConfiguration.class, SecurityFilterAutoConfiguration.class})
@Import(ErrorHandlingTest.ProbeController.class)
class ErrorHandlingTest {

    @Autowired
    private MockMvc mvc;

    record Item(@NotBlank String name, @NotNull BigDecimal amount, LocalDate date) {
    }

    @RestController
    static class ProbeController {

        @PostMapping("/probe")
        Item echo(@Valid @RequestBody Item item) {
            return item;
        }

        @GetMapping("/probe/param")
        int param(@RequestParam @Max(10) int n) {
            return n;
        }

        @GetMapping("/probe/page")
        PageResponse<String> page() {
            return PageResponse.from(new PageImpl<>(List.of("a"), PageRequest.of(1, 20), 21));
        }

        @GetMapping("/probe/throw")
        void fail(@RequestParam String type) {
            throw switch (type) {
                case "api" -> new ApiException(ErrorCode.SAVINGS_BALANCE_NEGATIVE, "Số dư ví \"Quỹ du lịch\" xuống dưới 0 ₫.");
                case "lock" -> new OptimisticLockingFailureException("stale");
                case "known-constraint" -> constraint("uq_budgets_total_period");
                case "unknown-constraint" -> constraint("fk_secret");
                default -> new IllegalStateException("secret internals");
            };
        }

        private static DataIntegrityViolationException constraint(String name) {
            return new DataIntegrityViolationException("secret sql", new org.hibernate.exception.ConstraintViolationException(
                    "secret sql", new SQLException("secret sql"), name));
        }
    }

    private org.springframework.test.web.servlet.ResultActions send(String json) throws Exception {
        return mvc.perform(post("/probe").contentType(MediaType.APPLICATION_JSON).content(json));
    }

    @Test
    void businessErrorHasFullProblemDetail() throws Exception {
        mvc.perform(get("/probe/throw").param("type", "api"))
                .andExpect(status().is(422))
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.type").value("urn:finora:problem:savings-balance-negative"))
                .andExpect(jsonPath("$.title").value("Ví tiết kiệm không được âm"))
                .andExpect(jsonPath("$.status").value(422))
                .andExpect(jsonPath("$.detail").value("Số dư ví \"Quỹ du lịch\" xuống dưới 0 ₫."))
                .andExpect(jsonPath("$.instance").value("/probe/throw"))
                .andExpect(jsonPath("$.code").value("SAVINGS_BALANCE_NEGATIVE"))
                .andExpect(jsonPath("$.errors").isEmpty())
                .andExpect(jsonPath("$.traceId").value(matchesPattern("[0-9a-f]{16}")));
        assertThat(MDC.get(TraceIdFilter.TRACE_ID)).isNull();
    }

    @Test
    void moneyIsStringInBothDirectionsAndNullFieldsAreKept() throws Exception {
        send("{\"name\":\"Ăn trưa\",\"amount\":\"1250000\"}")
                .andExpect(status().isOk())
                .andExpect(content().json("{\"name\":\"Ăn trưa\",\"amount\":\"1250000.00\",\"date\":null}",
                        org.springframework.test.json.JsonCompareMode.STRICT));
    }

    @Test
    void invalidBodyListsFieldErrorsInVietnamese() throws Exception {
        mvc.perform(post("/probe").header("Accept-Language", "en").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\" \",\"amount\":\"1\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_FAILED"))
                .andExpect(jsonPath("$.errors.length()").value(1))
                .andExpect(jsonPath("$.errors[0].field").value("name"))
                .andExpect(jsonPath("$.errors[0].code").value("NOT_BLANK"))
                .andExpect(jsonPath("$.errors[0].message").value("Không được để trống"));
    }

    @Test
    void invalidMoneyPointsAtField() throws Exception {
        for (String amount : List.of("\"12.50\"", "1250000", "\"abc\"")) {
            send("{\"name\":\"a\",\"amount\":" + amount + "}")
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.errors[0].field").value("amount"))
                    .andExpect(jsonPath("$.errors[0].code").value("INVALID_MONEY"));
        }
    }

    @Test
    void otherUnreadableBodies() throws Exception {
        send("{\"name\":\"a\",\"amount\":\"1\",\"date\":\"31/12/2026\"}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors[0].field").value("date"))
                .andExpect(jsonPath("$.errors[0].code").value("INVALID_FORMAT"));
        for (String broken : List.of("{oops", "")) {
            send(broken).andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.code").value("VALIDATION_FAILED"))
                    .andExpect(jsonPath("$.errors").isEmpty());
        }
    }

    @Test
    void invalidQueryParameters() throws Exception {
        mvc.perform(get("/probe/param").param("n", "11")).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors[0].field").value("n"))
                .andExpect(jsonPath("$.errors[0].code").value("MAX"))
                .andExpect(jsonPath("$.errors[0].message").value("Phải nhỏ hơn hoặc bằng 10"));
        mvc.perform(get("/probe/param").param("n", "x")).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors[0].code").value("INVALID_FORMAT"));
        mvc.perform(get("/probe/param")).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors[0].field").value("n"));
    }

    @Test
    void databaseErrorsAreTranslated() throws Exception {
        mvc.perform(get("/probe/throw").param("type", "lock")).andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("CONCURRENT_MODIFICATION"));
        mvc.perform(get("/probe/throw").param("type", "known-constraint")).andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("BUDGET_DUPLICATE"));
    }

    @Test
    void unexpectedErrorsDoNotLeakInternals() throws Exception {
        for (String type : List.of("unknown-constraint", "other")) {
            mvc.perform(get("/probe/throw").param("type", type)).andExpect(status().isInternalServerError())
                    .andExpect(jsonPath("$.code").value("INTERNAL_ERROR"))
                    .andExpect(content().string(not(containsString("secret"))));
        }
    }

    @Test
    void frameworkErrorsUseSameFormat() throws Exception {
        mvc.perform(get("/no-such-path")).andExpect(status().isNotFound()).andExpect(jsonPath("$.code").value("NOT_FOUND"));
        mvc.perform(get("/probe")).andExpect(status().isMethodNotAllowed()).andExpect(jsonPath("$.code").value("METHOD_NOT_ALLOWED"));
        mvc.perform(post("/probe").contentType(MediaType.TEXT_PLAIN).content("x"))
                .andExpect(status().isUnsupportedMediaType()).andExpect(jsonPath("$.code").value("UNSUPPORTED_MEDIA_TYPE"));
        mvc.perform(get("/error").requestAttr(RequestDispatcher.ERROR_STATUS_CODE, 500)
                        .requestAttr(RequestDispatcher.ERROR_REQUEST_URI, "/api/v1/x"))
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.code").value("INTERNAL_ERROR"))
                .andExpect(jsonPath("$.instance").value("/api/v1/x"));
    }

    @Test
    void pageResponseShape() throws Exception {
        mvc.perform(get("/probe/page")).andExpect(content().json(
                "{\"items\":[\"a\"],\"page\":1,\"size\":20,\"totalElements\":21,\"totalPages\":2}",
                org.springframework.test.json.JsonCompareMode.STRICT));
    }
}
