package vn.finora.config;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;

class MailPropertiesTest {

    private static final MailProperties.Sender SENDER = new MailProperties.Sender("no-reply@example.com");

    @Test
    void trailingSlashIsRemoved() {
        assertThat(new MailProperties("https://example.com/", SENDER).baseUrl()).isEqualTo("https://example.com");
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(strings = {"", "example.com", "ftp://example.com", "/reset"})
    void incompleteAddressStopsTheApp(String baseUrl) {
        assertThatThrownBy(() -> new MailProperties(baseUrl, SENDER)).hasMessageContaining("APP_BASE_URL");
    }
}
