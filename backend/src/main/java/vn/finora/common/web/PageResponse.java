package vn.finora.common.web;

import java.util.List;
import org.springframework.data.domain.Page;

public record PageResponse<T>(List<T> items, int page, int size, long totalElements, int totalPages) {

    /** Số trang lớn nhất nhận từ request; nhân với cỡ trang vẫn nằm trong giới hạn của Spring Data. */
    public static final int MAX_PAGE = 1_000_000;

    public static <T> PageResponse<T> from(Page<T> page) {
        return new PageResponse<>(
                page.getContent(), page.getNumber(), page.getSize(), page.getTotalElements(), page.getTotalPages());
    }
}
