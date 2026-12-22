package vn.finora.common.web;

/** Tham số lọc {@code status} của các danh sách có lưu trữ (ví, danh mục). */
public enum StatusFilter {
    ACTIVE, ARCHIVED, ALL;

    public boolean accepts(Enum<?> status) {
        return this == ALL || name().equals(status.name());
    }
}
