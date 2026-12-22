package vn.finora.common.money;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.math.BigDecimal;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.json.JsonMapper;
import tools.jackson.databind.module.SimpleModule;

class MoneyJsonTest {

    private final JsonMapper mapper = JsonMapper.builder()
            .addModule(new SimpleModule()
                    .addSerializer(BigDecimal.class, new MoneyJson.Serializer())
                    .addDeserializer(BigDecimal.class, new MoneyJson.Deserializer()))
            .build();

    @ParameterizedTest
    @CsvSource({"1250000, 1250000.00", "-50000.0, -50000.00", "0, 0.00", "1E+6, 1000000.00", "99999999999999999.00, 99999999999999999.00"})
    void writesStringWithTwoDecimals(String value, String expected) {
        assertThat(mapper.writeValueAsString(new BigDecimal(value))).isEqualTo('"' + expected + '"');
    }

    @Test
    void refusesToRoundSilently() {
        assertThatThrownBy(() -> mapper.writeValueAsString(new BigDecimal("0.005"))).isInstanceOf(ArithmeticException.class);
    }

    @ParameterizedTest
    @CsvSource({"1250000, 1250000.00", "1250000.0, 1250000.00", "-50000.00, -50000.00", "99999999999999999, 99999999999999999.00"})
    void readsStrings(String input, String expected) {
        assertThat(mapper.readValue('"' + input + '"', BigDecimal.class)).isEqualTo(new BigDecimal(expected));
    }

    @ParameterizedTest
    @ValueSource(strings = {"1250000", "12.5", "\"12.50\"", "\"1.000\"", "\"1,000\"", "\"1e6\"", "\"\"", "\" 1\"", "\"abc\"", "\"100000000000000000\"", "true", "{}"})
    void rejectsEverythingElse(String json) {
        assertThatThrownBy(() -> mapper.readValue(json, BigDecimal.class)).isInstanceOf(JacksonException.class);
    }
}
