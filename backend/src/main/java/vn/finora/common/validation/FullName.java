package vn.finora.common.validation;

import jakarta.validation.Constraint;
import jakarta.validation.Payload;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/** Họ tên người dùng: bắt buộc, tối đa 100 ký tự, không có ký tự điều khiển. */
@NotBlank
@Size(max = 100, message = "Tối đa {max} ký tự")
@Pattern(regexp = "\\P{Cntrl}*", message = "Họ tên có ký tự không hợp lệ")
@Constraint(validatedBy = {})
@Target({ElementType.FIELD, ElementType.PARAMETER, ElementType.RECORD_COMPONENT})
@Retention(RetentionPolicy.RUNTIME)
public @interface FullName {

    String message() default "Họ tên không hợp lệ";

    Class<?>[] groups() default {};

    Class<? extends Payload>[] payload() default {};
}
