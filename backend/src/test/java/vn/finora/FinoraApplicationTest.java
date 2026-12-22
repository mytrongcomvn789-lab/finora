package vn.finora;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Clock;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.core.env.Environment;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import vn.finora.common.time.AppClock;
import vn.finora.support.PostgresTestContainer;

@SpringBootTest
@ActiveProfiles("test")
@Import(PostgresTestContainer.class)
class FinoraApplicationTest {

    @Autowired
    private Environment environment;

    @Autowired
    private Clock clock;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Test
    void startsWithTestProfileOnly() {
        assertThat(environment.getActiveProfiles()).containsExactly("test");
        assertThat(clock.getZone()).isEqualTo(AppClock.ZONE);
    }

    @Test
    void connectsToPostgres17() {
        assertThat(jdbcTemplate.queryForObject("show server_version", String.class)).startsWith("17.");
    }

    @Test
    void databaseSessionUsesVietnamTimeZone() {
        assertThat(jdbcTemplate.queryForObject("show timezone", String.class)).isEqualTo(AppClock.ZONE.getId());
    }
}
