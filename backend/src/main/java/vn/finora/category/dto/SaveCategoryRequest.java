package vn.finora.category.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.util.Locale;
import vn.finora.category.entity.CategoryType;
import vn.finora.common.validation.Texts;

/** Dùng chung cho tạo và sửa. */
public record SaveCategoryRequest(
        @NotBlank @Size(max = 50, message = "Tối đa {max} ký tự") String name,
        @NotNull CategoryType type,
        @NotNull String icon,
        @NotNull @Pattern(regexp = "#[0-9A-F]{6}", message = "Màu phải có dạng #RRGGBB") String color,
        @Size(max = 255, message = "Tối đa {max} ký tự") String description) {

    public SaveCategoryRequest {
        name = Texts.blankToNull(name);
        description = Texts.blankToNull(description);
        color = color == null ? null : color.toUpperCase(Locale.ROOT);
    }
}
