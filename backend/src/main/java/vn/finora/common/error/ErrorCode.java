package vn.finora.common.error;

import java.net.URI;
import java.util.Locale;
import org.springframework.http.HttpStatus;

/** Mã lỗi trả cho client. Phải khớp bảng mã lỗi trong docs/API_SPECIFICATION.md §2.3. */
public enum ErrorCode {

    VALIDATION_FAILED(HttpStatus.BAD_REQUEST, "Dữ liệu không hợp lệ"),
    UNAUTHENTICATED(HttpStatus.UNAUTHORIZED, "Bạn cần đăng nhập"),
    INVALID_CREDENTIALS(HttpStatus.UNAUTHORIZED, "Email hoặc mật khẩu không đúng"),
    CSRF_INVALID(HttpStatus.FORBIDDEN, "Phiên làm việc không hợp lệ, vui lòng thử lại"),
    NOT_FOUND(HttpStatus.NOT_FOUND, "Không tìm thấy dữ liệu"),
    METHOD_NOT_ALLOWED(HttpStatus.METHOD_NOT_ALLOWED, "Thao tác không được hỗ trợ"),
    UNSUPPORTED_MEDIA_TYPE(HttpStatus.UNSUPPORTED_MEDIA_TYPE, "Định dạng dữ liệu không được hỗ trợ"),
    CONCURRENT_MODIFICATION(HttpStatus.CONFLICT, "Dữ liệu đã được thay đổi ở nơi khác"),
    RATE_LIMITED(HttpStatus.TOO_MANY_REQUESTS, "Bạn thao tác quá nhanh, vui lòng thử lại sau"),
    INTERNAL_ERROR(HttpStatus.INTERNAL_SERVER_ERROR, "Hệ thống gặp lỗi, vui lòng thử lại sau"),
    EMAIL_ALREADY_USED(HttpStatus.CONFLICT, "Email đã được đăng ký"),
    INVALID_RESET_TOKEN(HttpStatus.BAD_REQUEST, "Liên kết đặt lại mật khẩu không hợp lệ hoặc đã hết hạn"),
    CURRENT_PASSWORD_INCORRECT(HttpStatus.UNPROCESSABLE_CONTENT, "Mật khẩu hiện tại không đúng"),
    AVATAR_INVALID_FORMAT(HttpStatus.BAD_REQUEST, "Ảnh phải là JPG, PNG hoặc WebP"),
    AVATAR_TOO_LARGE(HttpStatus.CONTENT_TOO_LARGE, "Ảnh lớn hơn 2 MB"),
    WALLET_ARCHIVED(HttpStatus.UNPROCESSABLE_CONTENT, "Ví đã lưu trữ"),
    WALLET_HAS_TRANSACTIONS(HttpStatus.CONFLICT, "Ví đã có giao dịch, chỉ lưu trữ được"),
    WALLET_LINKED_TO_GOAL(HttpStatus.CONFLICT, "Ví đang gắn mục tiêu tiết kiệm"),
    WALLET_IN_USE_BY_RECURRING(HttpStatus.CONFLICT, "Ví đang được quy tắc định kỳ dùng"),
    WALLET_TYPE_CHANGE_NOT_ALLOWED(HttpStatus.CONFLICT, "Không đổi được loại ví đang gắn mục tiêu tiết kiệm"),
    SAVINGS_BALANCE_NEGATIVE(HttpStatus.UNPROCESSABLE_CONTENT, "Ví tiết kiệm không được âm"),
    ADJUSTMENT_NO_DIFFERENCE(HttpStatus.UNPROCESSABLE_CONTENT, "Số dư thực tế bằng số dư hiện tại"),
    CATEGORY_ARCHIVED(HttpStatus.UNPROCESSABLE_CONTENT, "Danh mục đã lưu trữ"),
    CATEGORY_TYPE_MISMATCH(HttpStatus.UNPROCESSABLE_CONTENT, "Danh mục không khớp loại giao dịch"),
    CATEGORY_HAS_TRANSACTIONS(HttpStatus.CONFLICT, "Danh mục đã có giao dịch, chỉ lưu trữ được"),
    CATEGORY_IN_USE(HttpStatus.CONFLICT, "Danh mục đang dùng trong ngân sách hoặc quy tắc định kỳ"),
    CATEGORY_SYSTEM_LOCKED(HttpStatus.CONFLICT, "Không xoá hay lưu trữ được danh mục \"Khác\""),
    CATEGORY_NAME_DUPLICATE(HttpStatus.CONFLICT, "Tên danh mục đã tồn tại"),
    CATEGORY_TYPE_CHANGE_NOT_ALLOWED(HttpStatus.CONFLICT, "Không đổi được loại của danh mục đã dùng"),
    TRANSFER_SAME_WALLET(HttpStatus.UNPROCESSABLE_CONTENT, "Ví nguồn trùng ví đích"),
    TRANSACTION_TYPE_NOT_ALLOWED(HttpStatus.UNPROCESSABLE_CONTENT, "Loại giao dịch không được phép"),
    TRANSACTION_DATE_IN_FUTURE(HttpStatus.UNPROCESSABLE_CONTENT, "Ngày giao dịch không được sau hôm nay"),
    OPENING_BALANCE_MANAGED_BY_WALLET(HttpStatus.CONFLICT, "Số dư đầu kỳ chỉ sửa được trong phần Ví"),
    TRANSACTION_NOT_DELETED(HttpStatus.CONFLICT, "Giao dịch chưa bị xoá"),
    BUDGET_DUPLICATE(HttpStatus.CONFLICT, "Đã có ngân sách cho danh mục và loại kỳ này"),
    GOAL_CANCELLED(HttpStatus.UNPROCESSABLE_CONTENT, "Mục tiêu đã huỷ"),
    SAVINGS_WALLET_ALREADY_LINKED(HttpStatus.CONFLICT, "Ví tiết kiệm đã gắn mục tiêu khác"),
    WALLET_NOT_SAVINGS(HttpStatus.UNPROCESSABLE_CONTENT, "Ví được chọn không phải ví tiết kiệm"),
    CONTRIBUTION_WALLET_INVALID(HttpStatus.UNPROCESSABLE_CONTENT, "Ví được chọn trùng với ví của mục tiêu"),
    RECURRING_NOT_ACTIVE(HttpStatus.CONFLICT, "Quy tắc định kỳ không ở trạng thái phù hợp"),
    RECURRING_START_IN_PAST(HttpStatus.UNPROCESSABLE_CONTENT, "Ngày bắt đầu không được trước hôm nay"),
    EXECUTION_NOT_PENDING(HttpStatus.CONFLICT, "Kỳ này không còn chờ xác nhận"),
    REPORT_RANGE_TOO_LARGE(HttpStatus.UNPROCESSABLE_CONTENT, "Khoảng thời gian quá dài"),
    EXPORT_IN_PROGRESS(HttpStatus.CONFLICT, "Bạn đang xuất một file khác, vui lòng chờ file đó xong rồi thử lại");

    private final HttpStatus status;
    private final String title;

    ErrorCode(HttpStatus status, String title) {
        this.status = status;
        this.title = title;
    }

    public HttpStatus status() {
        return status;
    }

    public String title() {
        return title;
    }

    public URI type() {
        return URI.create("urn:finora:problem:" + name().toLowerCase(Locale.ROOT).replace('_', '-'));
    }
}
