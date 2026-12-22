package vn.finora.common.validation;

import jakarta.validation.Constraint;
import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;
import jakarta.validation.Payload;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;
import java.nio.charset.StandardCharsets;

/**
 * Mật khẩu đặt mới: ít nhất 8 ký tự, tối đa 72 byte UTF-8. BCrypt chỉ nhận 72 byte, mà chữ có dấu
 * chiếm 2–3 byte nên không giới hạn theo số ký tự được.
 */
@Constraint(validatedBy = NewPassword.Validator.class)
@Target({ElementType.FIELD, ElementType.PARAMETER, ElementType.RECORD_COMPONENT})
@Retention(RetentionPolicy.RUNTIME)
public @interface NewPassword {

    String message() default "Mật khẩu phải có ít nhất 8 ký tự";

    Class<?>[] groups() default {};

    Class<? extends Payload>[] payload() default {};

    class Validator implements ConstraintValidator<NewPassword, String> {

        private static final int MIN_CHARACTERS = 8;
        private static final int MAX_BYTES = 72;

        @Override
        public boolean isValid(String value, ConstraintValidatorContext context) {
            if (value == null) {
                return true;
            }
            if (!fitsBcrypt(value)) {
                context.disableDefaultConstraintViolation();
                context.buildConstraintViolationWithTemplate("Mật khẩu quá dài").addConstraintViolation();
                return false;
            }
            return value.codePointCount(0, value.length()) >= MIN_CHARACTERS;
        }

        public static boolean fitsBcrypt(String password) {
            return password.getBytes(StandardCharsets.UTF_8).length <= MAX_BYTES;
        }
    }
}
