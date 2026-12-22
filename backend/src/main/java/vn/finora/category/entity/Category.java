package vn.finora.category.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.annotations.UpdateTimestamp;
import org.hibernate.type.SqlTypes;

@Entity
@Table(name = "categories")
public class Category {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, updatable = false)
    private Long userId;

    @Column(nullable = false, length = 50)
    private String name;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 16)
    private CategoryType type;

    @Column(nullable = false, length = 50)
    private String icon;

    @JdbcTypeCode(SqlTypes.CHAR)
    @Column(nullable = false, length = 7)
    private String color;

    private String description;

    @Column(name = "is_default", nullable = false, updatable = false)
    private boolean isDefault;

    @Enumerated(EnumType.STRING)
    @Column(updatable = false, length = 16)
    private CategorySystemKey systemKey;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 16)
    private CategoryStatus status = CategoryStatus.ACTIVE;

    @CreationTimestamp
    @Column(nullable = false, updatable = false)
    private Instant createdAt;

    @UpdateTimestamp
    @Column(nullable = false)
    private Instant updatedAt;

    protected Category() {
    }

    /** Danh mục trong bộ mặc định, sao chép cho người dùng khi đăng ký. */
    public static Category ofDefault(Long userId, CategoryType type, String name, String icon, String color, CategorySystemKey systemKey) {
        Category category = new Category();
        category.userId = userId;
        category.type = type;
        category.name = name;
        category.icon = icon;
        category.color = color;
        category.systemKey = systemKey;
        category.isDefault = true;
        return category;
    }

    public Long getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public CategoryType getType() {
        return type;
    }

    public String getIcon() {
        return icon;
    }

    public String getColor() {
        return color;
    }

    public CategoryStatus getStatus() {
        return status;
    }
}
