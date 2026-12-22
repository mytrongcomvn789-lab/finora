package vn.finora.common.error;

import java.util.List;

/** Lỗi nghiệp vụ có chủ đích; {@code detail} hiển thị cho người dùng nên phải là tiếng Việt. */
public class ApiException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    private final ErrorCode code;
    private final transient List<FieldProblem> errors;

    public ApiException(ErrorCode code) {
        this(code, code.title());
    }

    public ApiException(ErrorCode code, String detail) {
        this(code, detail, List.of());
    }

    public ApiException(ErrorCode code, String detail, List<FieldProblem> errors) {
        super(detail);
        this.code = code;
        this.errors = List.copyOf(errors);
    }

    /** Lỗi nghiệp vụ gắn với một trường của request. */
    public static ApiException onField(ErrorCode code, String field, String message) {
        return new ApiException(code, message, List.of(new FieldProblem(field, code.name(), message)));
    }

    /** {@code version} client gửi không còn là mới nhất. */
    public static ApiException changedElsewhere() {
        return new ApiException(ErrorCode.CONCURRENT_MODIFICATION, "Vui lòng tải lại trang rồi thử lại.");
    }

    public ErrorCode code() {
        return code;
    }

    public List<FieldProblem> errors() {
        return errors;
    }
}
