package vn.finora.common.security;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.mock.web.MockHttpServletRequest;

class ClientIpResolverTest {

    private static final String SECRET = "test-only-proxy-secret-0123456789abcdef";

    private final ClientIpResolver resolver = new ClientIpResolver(new ProxyProperties(SECRET));

    private static MockHttpServletRequest request(String secret) {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setRemoteAddr("198.51.100.1");
        request.addHeader("X-Finora-Client-IP", "203.0.113.9");
        if (secret != null) {
            request.addHeader("X-Finora-Proxy-Secret", secret);
        }
        return request;
    }

    @Test
    void trustsClientIpFromProxyWithSecret() {
        assertThat(resolver.resolve(request(SECRET))).isEqualTo("203.0.113.9");
    }

    /** T-AUTH-7. */
    @ParameterizedTest
    @ValueSource(strings = {"", "sai", SECRET + "x"})
    void ignoresClientIpWithWrongSecret(String secret) {
        assertThat(resolver.resolve(request(secret))).isEqualTo("198.51.100.1");
        assertThat(resolver.resolve(request(null))).isEqualTo("198.51.100.1");
    }
}
