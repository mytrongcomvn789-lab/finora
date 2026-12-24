package vn.finora.common.error;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.ConstraintViolationException;
import java.math.BigDecimal;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.stream.Collectors;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.TypeMismatchException;
import org.springframework.context.MessageSourceResolvable;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.validation.FieldError;
import org.springframework.validation.ObjectError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.ServletWebRequest;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.method.annotation.HandlerMethodValidationException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;
import tools.jackson.databind.DatabindException;
import tools.jackson.databind.exc.MismatchedInputException;

/** Chuyển mọi exception thành {@code ProblemDetail} theo docs/ARCHITECTURE.md §11. */
@RestControllerAdvice
public class GlobalExceptionHandler extends ResponseEntityExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);
    private static final String CHECK_FIELDS = "Vui lòng kiểm tra lại dữ liệu đã nhập.";

    @ExceptionHandler
    ResponseEntity<Object> handleApi(ApiException ex, WebRequest request) {
        HttpHeaders headers = new HttpHeaders();
        if (ex instanceof RateLimitedException limited) {
            headers.set(HttpHeaders.RETRY_AFTER, String.valueOf(limited.retryAfterSeconds()));
        }
        return respond(ex.code(), ex.getMessage(), ex.errors(), headers, request);
    }

    @ExceptionHandler
    ResponseEntity<Object> handleConstraintViolation(ConstraintViolationException ex, WebRequest request) {
        List<FieldProblem> errors = ex.getConstraintViolations().stream()
                .map(violation -> {
                    String path = violation.getPropertyPath().toString();
                    String annotation = violation.getConstraintDescriptor().getAnnotation().annotationType().getSimpleName();
                    return new FieldProblem(path.substring(path.lastIndexOf('.') + 1), toCode(annotation), violation.getMessage());
                })
                .toList();
        return invalid(errors, new HttpHeaders(), request);
    }

    @ExceptionHandler
    ResponseEntity<Object> handleOptimisticLock(OptimisticLockingFailureException ex, WebRequest request) {
        return respond(ErrorCode.CONCURRENT_MODIFICATION, "Vui lòng tải lại trang rồi thử lại.", List.of(), new HttpHeaders(), request);
    }

    @ExceptionHandler
    ResponseEntity<Object> handleDataIntegrity(DataIntegrityViolationException ex, WebRequest request) {
        Optional<ErrorCode> code = ConstraintErrors.find(ex);
        if (code.isPresent()) {
            return respond(code.get(), code.get().title(), List.of(), new HttpHeaders(), request);
        }
        return ConstraintErrors.unstorableValue(ex)
                .map(detail -> respond(ErrorCode.VALIDATION_FAILED, detail, List.of(), new HttpHeaders(), request))
                .orElseGet(() -> handleUnexpected(ex, request));
    }

    /** Để Spring Security xử lý ({@code SecurityProblemHandler}), nếu không sẽ bị coi là lỗi 500. */
    @ExceptionHandler({AuthenticationException.class, AccessDeniedException.class})
    void rethrowSecurityErrors(RuntimeException ex) {
        throw ex;
    }

    @ExceptionHandler
    ResponseEntity<Object> handleUnexpected(Exception ex, WebRequest request) {
        log.error("Lỗi không lường trước", ex);
        return respond(ErrorCode.INTERNAL_ERROR, ErrorCode.INTERNAL_ERROR.title(), List.of(), new HttpHeaders(), request);
    }

    @Override
    protected ResponseEntity<Object> handleMethodArgumentNotValid(
            MethodArgumentNotValidException ex, HttpHeaders headers, HttpStatusCode status, WebRequest request) {
        return invalid(ex.getAllErrors().stream().map(GlobalExceptionHandler::toFieldProblem).toList(), headers, request);
    }

    @Override
    protected ResponseEntity<Object> handleHandlerMethodValidationException(
            HandlerMethodValidationException ex, HttpHeaders headers, HttpStatusCode status, WebRequest request) {
        List<FieldProblem> errors = ex.getParameterValidationResults().stream()
                .flatMap(result -> result.getResolvableErrors().stream()
                        .map(error -> error instanceof ObjectError objectError
                                ? toFieldProblem(objectError)
                                : new FieldProblem(result.getMethodParameter().getParameterName(), lastCode(error), error.getDefaultMessage())))
                .toList();
        return invalid(errors, headers, request);
    }

    @Override
    protected ResponseEntity<Object> handleHttpMessageNotReadable(
            HttpMessageNotReadableException ex, HttpHeaders headers, HttpStatusCode status, WebRequest request) {
        if (ex.getCause() instanceof DatabindException cause && !cause.getPath().isEmpty()) {
            boolean money = cause instanceof MismatchedInputException mismatch && mismatch.getTargetType() == BigDecimal.class;
            return invalid(List.of(money
                    ? new FieldProblem(toFieldPath(cause), "INVALID_MONEY", "Số tiền không hợp lệ")
                    : new FieldProblem(toFieldPath(cause), "INVALID_FORMAT", "Giá trị không đúng định dạng")), headers, request);
        }
        return respond(ErrorCode.VALIDATION_FAILED, "Nội dung gửi lên thiếu hoặc không đúng định dạng JSON.", List.of(), headers, request);
    }

    @Override
    protected ResponseEntity<Object> handleTypeMismatch(
            TypeMismatchException ex, HttpHeaders headers, HttpStatusCode status, WebRequest request) {
        String field = ex instanceof MethodArgumentTypeMismatchException argument ? argument.getName() : ex.getPropertyName();
        return invalid(List.of(new FieldProblem(field, "INVALID_FORMAT", "Giá trị không đúng định dạng")), headers, request);
    }

    @Override
    protected ResponseEntity<Object> handleMissingServletRequestParameter(
            MissingServletRequestParameterException ex, HttpHeaders headers, HttpStatusCode status, WebRequest request) {
        return invalid(List.of(new FieldProblem(ex.getParameterName(), "NOT_NULL", "Không được để trống")), headers, request);
    }

    /** Các lỗi còn lại của Spring MVC (404, 405, 415...); không dùng thông điệp tiếng Anh của framework. */
    @Override
    protected ResponseEntity<Object> handleExceptionInternal(
            Exception ex, Object body, HttpHeaders headers, HttpStatusCode status, WebRequest request) {
        if (status.is5xxServerError()) {
            return handleUnexpected(ex, request);
        }
        ErrorCode code = fromStatus(status);
        return respond(code, code.title(), List.of(), headers, request);
    }

    static ErrorCode fromStatus(HttpStatusCode status) {
        return switch (HttpStatus.resolve(status.value())) {
            case NOT_FOUND -> ErrorCode.NOT_FOUND;
            case METHOD_NOT_ALLOWED -> ErrorCode.METHOD_NOT_ALLOWED;
            case UNSUPPORTED_MEDIA_TYPE -> ErrorCode.UNSUPPORTED_MEDIA_TYPE;
            case CONTENT_TOO_LARGE -> ErrorCode.AVATAR_TOO_LARGE; // chỉ có ảnh đại diện là upload
            case null, default -> status.is4xxClientError() ? ErrorCode.VALIDATION_FAILED : ErrorCode.INTERNAL_ERROR;
        };
    }

    private static ResponseEntity<Object> invalid(List<FieldProblem> errors, HttpHeaders headers, WebRequest request) {
        return respond(ErrorCode.VALIDATION_FAILED, CHECK_FIELDS, errors, headers, request);
    }

    private static ResponseEntity<Object> respond(
            ErrorCode code, String detail, List<FieldProblem> errors, HttpHeaders headers, WebRequest request) {
        HttpServletRequest servletRequest = ((ServletWebRequest) request).getRequest();
        return new ResponseEntity<>(Problems.of(code, detail, errors, servletRequest.getRequestURI()), headers, code.status());
    }

    private static FieldProblem toFieldProblem(ObjectError error) {
        String field = error instanceof FieldError fieldError ? fieldError.getField() : null;
        return new FieldProblem(field, lastCode(error), error.getDefaultMessage());
    }

    /** Mã cuối cùng là tên annotation, ví dụ {@code NotBlank}. */
    private static String lastCode(MessageSourceResolvable error) {
        String[] codes = error.getCodes();
        return codes == null || codes.length == 0 ? "INVALID" : toCode(codes[codes.length - 1]);
    }

    /** {@code NotBlank} thành {@code NOT_BLANK}. */
    private static String toCode(String annotationName) {
        return annotationName.replaceAll("(?<=[a-z0-9])(?=[A-Z])", "_").toUpperCase(Locale.ROOT);
    }

    /** Đường dẫn trường trong JSON, ví dụ {@code items[0].amount}. */
    private static String toFieldPath(DatabindException ex) {
        return ex.getPath().stream()
                .map(ref -> ref.getPropertyName() != null ? "." + ref.getPropertyName() : "[" + ref.getIndex() + "]")
                .collect(Collectors.joining())
                .replaceFirst("^\\.", "");
    }
}
