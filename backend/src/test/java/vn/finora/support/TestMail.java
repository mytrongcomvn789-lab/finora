package vn.finora.support;

import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;

@TestConfiguration(proxyBeanMethods = false)
public class TestMail {

    @Bean
    @Primary
    FakeMailSender fakeMailSender() {
        return new FakeMailSender();
    }
}
