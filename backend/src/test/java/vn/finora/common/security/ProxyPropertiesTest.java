package vn.finora.common.security;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;

class ProxyPropertiesTest {

    @ParameterizedTest
    @NullSource
    @ValueSource(strings = {"", "0123456789012345678901234567890", "change-me-to-a-random-string-of-32-bytes-or-more"})
    void rejectsWeakSecrets(String secret) {
        assertThatThrownBy(() -> new ProxyProperties(secret)).hasMessageContaining("PROXY_SHARED_SECRET");
    }

    @Test
    void doesNotPrintSecret() {
        String secret = "0123456789".repeat(4);
        assertThat(new ProxyProperties(secret).toString()).doesNotContain(secret);
    }
}
