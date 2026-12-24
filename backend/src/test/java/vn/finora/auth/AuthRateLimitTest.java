package vn.finora.auth;

import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.web.servlet.MockMvc;
import vn.finora.support.Browser;
import vn.finora.support.IntegrationTest;

/** Đồng hồ của integration test đứng yên nên lượt đã dùng không tự hồi. */
@IntegrationTest
class AuthRateLimitTest {

    @Autowired
    private MockMvc mvc;

    /** T-AUTH-7. */
    @Test
    void correctPasswordIsAlsoBlockedAfterFiveAttempts() throws Exception {
        String email = Browser.newEmail();
        new Browser(mvc).register(email);
        Browser attacker = new Browser(mvc);
        for (int i = 0; i < 5; i++) {
            attacker.login(i % 2 == 0 ? email : email.toUpperCase(), "sai-mat-khau").andExpect(status().isUnauthorized());
        }
        attacker.login(email, Browser.PASSWORD)
                .andExpect(status().isTooManyRequests())
                .andExpect(header().string("Retry-After", "12"))
                .andExpect(jsonPath("$.code").value("RATE_LIMITED"))
                .andExpect(jsonPath("$.detail").value("Bạn đã thử quá nhiều lần. Vui lòng thử lại sau 12 giây."));
        // Chủ tài khoản ở IP khác không bị ảnh hưởng
        new Browser(mvc).login(email, Browser.PASSWORD).andExpect(status().isOk());
    }

    @Test
    void registrationIsLimitedPerIpButInvalidFormsAreFree() throws Exception {
        Browser browser = new Browser(mvc);
        for (int i = 0; i < 6; i++) {
            browser.register("khong-phai-email").andExpect(status().isBadRequest());
        }
        for (int i = 0; i < 5; i++) {
            browser.register(Browser.newEmail()).andExpect(status().isCreated());
        }
        browser.register(Browser.newEmail()).andExpect(status().isTooManyRequests()).andExpect(header().string("Retry-After", "720"));
    }
}
