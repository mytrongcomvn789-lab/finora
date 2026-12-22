package vn.finora.common.time;

import java.time.Clock;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.util.TimeZone;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Đồng hồ chung của ứng dụng. Mọi nơi cần "bây giờ" hay "hôm nay" phải inject {@link Clock} này,
 * không gọi {@code LocalDate.now()} trực tiếp, để đúng giờ Việt Nam và test được.
 */
@Configuration(proxyBeanMethods = false)
public class AppClock {

    public static final ZoneId ZONE = ZoneId.of("Asia/Ho_Chi_Minh");

    /**
     * Đặt múi giờ mặc định của JVM; phải gọi trước khi mở kết nối database. Windows báo múi giờ Việt Nam
     * bằng tên cũ "Asia/Saigon", driver PostgreSQL gửi nguyên tên này lên server và bị từ chối.
     */
    public static void useAsJvmDefault() {
        TimeZone.setDefault(TimeZone.getTimeZone(ZONE));
    }

    /** Thời điểm trả cho client luôn theo giờ Việt Nam. */
    public static OffsetDateTime toLocal(Instant instant) {
        return instant == null ? null : instant.atZone(ZONE).toOffsetDateTime();
    }

    @Bean
    public Clock clock() {
        return Clock.system(ZONE);
    }
}
