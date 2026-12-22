package vn.finora;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.security.autoconfigure.UserDetailsServiceAutoConfiguration;
import vn.finora.common.time.AppClock;

// Đăng nhập do module auth xử lý, không dùng tài khoản mặc định mà Spring tự tạo
@SpringBootApplication(exclude = UserDetailsServiceAutoConfiguration.class)
public class FinoraApplication {

    public static void main(String[] args) {
        AppClock.useAsJvmDefault();
        SpringApplication.run(FinoraApplication.class, args);
    }
}
