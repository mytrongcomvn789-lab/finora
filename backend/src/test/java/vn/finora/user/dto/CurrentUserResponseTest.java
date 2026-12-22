package vn.finora.user.dto;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class CurrentUserResponseTest {

    @ParameterizedTest
    @CsvSource({"Nguyễn Văn An, NA", "An, A", "đặng  ánh, ĐÁ", "Trần Thị 😀, T😀"})
    void initials(String fullName, String expected) {
        assertThat(CurrentUserResponse.initials(fullName)).isEqualTo(expected);
    }
}
