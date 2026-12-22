package vn.finora.category.service;

import java.util.Optional;
import vn.finora.common.error.ErrorCode;

/** Module nào tham chiếu tới danh mục thì cài đặt interface này, để danh mục đang dùng không bị xoá hay đổi loại. */
public interface CategoryUsage {

    /** Mã lỗi khi xoá danh mục đang được module này dùng; rỗng nếu không dùng. */
    Optional<ErrorCode> find(Long userId, Long categoryId);
}
