package vn.finora.category.dto;

import java.time.OffsetDateTime;
import vn.finora.category.entity.Category;
import vn.finora.category.entity.CategoryStatus;
import vn.finora.category.entity.CategoryType;
import vn.finora.common.time.AppClock;

public record CategoryResponse(Long id, String name, CategoryType type, String icon, String color, String description,
        boolean isDefault, boolean isSystem, CategoryStatus status, OffsetDateTime createdAt, OffsetDateTime updatedAt) {

    public static CategoryResponse of(Category category) {
        return new CategoryResponse(category.getId(), category.getName(), category.getType(), category.getIcon(), category.getColor(),
                category.getDescription(), category.isDefault(), category.isSystem(), category.getStatus(),
                AppClock.toLocal(category.getCreatedAt()), AppClock.toLocal(category.getUpdatedAt()));
    }
}
