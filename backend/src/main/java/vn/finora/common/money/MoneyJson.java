package vn.finora.common.money;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Optional;
import java.util.regex.Pattern;
import org.springframework.boot.jackson.JacksonComponent;
import tools.jackson.core.JsonGenerator;
import tools.jackson.core.JsonParser;
import tools.jackson.core.JsonToken;
import tools.jackson.databind.DeserializationContext;
import tools.jackson.databind.SerializationContext;
import tools.jackson.databind.ValueDeserializer;
import tools.jackson.databind.ValueSerializer;

/**
 * Mọi {@link BigDecimal} trong JSON là chuỗi có đúng 2 chữ số thập phân (docs/API_SPECIFICATION.md §1.2).
 */
@JacksonComponent
public class MoneyJson {

    private static final Pattern INPUT = Pattern.compile("-?\\d{1,17}(\\.0{1,2})?");

    /** Đọc số tiền client gửi, trong JSON hay trên URL; rỗng nếu sai định dạng. */
    public static Optional<BigDecimal> parse(String text) {
        return INPUT.matcher(text).matches() ? Optional.of(new BigDecimal(text).setScale(2, RoundingMode.UNNECESSARY)) : Optional.empty();
    }

    public static class Serializer extends ValueSerializer<BigDecimal> {

        /** Không tự làm tròn: giá trị có hơn 2 chữ số lẻ là lỗi tính toán, phải lộ ra thay vì bị che. */
        @Override
        public void serialize(BigDecimal value, JsonGenerator generator, SerializationContext context) {
            generator.writeString(value.setScale(2, RoundingMode.UNNECESSARY).toPlainString());
        }
    }

    public static class Deserializer extends ValueDeserializer<BigDecimal> {

        /** Chỉ nhận chuỗi; số JSON bị từ chối vì client có thể đã làm mất chính xác. */
        @Override
        public BigDecimal deserialize(JsonParser parser, DeserializationContext context) {
            if (!parser.hasToken(JsonToken.VALUE_STRING)) {
                return (BigDecimal) context.handleUnexpectedToken(BigDecimal.class, parser);
            }
            String text = parser.getString();
            Optional<BigDecimal> money = parse(text);
            return money.isPresent() ? money.get()
                    : (BigDecimal) context.handleWeirdStringValue(BigDecimal.class, text, "invalid money");
        }
    }
}
