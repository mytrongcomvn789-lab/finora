package vn.finora;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import vn.finora.common.time.AppClock;

@SpringBootApplication
public class FinoraApplication {

    public static void main(String[] args) {
        AppClock.useAsJvmDefault();
        SpringApplication.run(FinoraApplication.class, args);
    }
}
