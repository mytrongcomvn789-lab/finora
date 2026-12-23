package vn.finora.common.validation;

import java.time.LocalDate;
import vn.finora.common.error.ApiException;
import vn.finora.common.error.ErrorCode;

public final class Dates {

    private Dates() {
    }

    /** Năm quá xa vẫn đúng cú pháp ISO nhưng PostgreSQL không lưu được. */
    public static void requireUsable(String field, LocalDate date) {
        if (date.getYear() < 1 || date.getYear() > 9999) {
            throw ApiException.onField(ErrorCode.VALIDATION_FAILED, field, "Ngày không hợp lệ");
        }
    }
}
