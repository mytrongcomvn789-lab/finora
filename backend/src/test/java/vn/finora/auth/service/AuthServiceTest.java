package vn.finora.auth.service;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.password.PasswordEncoder;
import vn.finora.auth.dto.LoginRequest;
import vn.finora.common.error.ApiException;
import vn.finora.user.repository.UserRepository;
import vn.finora.user.service.UserService;

class AuthServiceTest {

    /** Nếu bỏ qua BCrypt khi email không tồn tại, thời gian phản hồi sẽ để lộ email nào đã đăng ký. */
    @Test
    void unknownEmailStillChecksAPasswordHash() {
        UserRepository users = mock(UserRepository.class);
        PasswordEncoder encoder = mock(PasswordEncoder.class);
        when(encoder.encode(any())).thenReturn("dummy-hash");
        when(encoder.matches(any(), any())).thenReturn(true);
        when(users.findByEmail(any())).thenReturn(Optional.empty());
        AuthService service = new AuthService(users, mock(UserService.class), encoder);

        assertThatThrownBy(() -> service.authenticate(new LoginRequest("a@example.com", "matkhau123"))).isInstanceOf(ApiException.class);
        verify(encoder).matches("matkhau123", "dummy-hash");
        verify(users).findByEmail(eq("a@example.com"));
    }
}
