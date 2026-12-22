package vn.finora.common.error;

import io.swagger.v3.oas.annotations.Hidden;
import jakarta.servlet.RequestDispatcher;
import jakarta.servlet.http.HttpServletRequest;
import java.util.List;
import org.springframework.boot.webmvc.error.ErrorController;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Lỗi xảy ra ngoài Spring MVC (trong filter, trong Tomcat) cũng trả đúng định dạng chung. */
@Hidden
@RestController
public class FallbackErrorController implements ErrorController {

    @RequestMapping("/error")
    ResponseEntity<ProblemDetail> error(HttpServletRequest request) {
        Object status = request.getAttribute(RequestDispatcher.ERROR_STATUS_CODE);
        Object path = request.getAttribute(RequestDispatcher.ERROR_REQUEST_URI);
        // Không có mã trạng thái nghĩa là ai đó gọi thẳng /error
        ErrorCode code = status instanceof Integer value
                ? GlobalExceptionHandler.fromStatus(HttpStatusCode.valueOf(value))
                : ErrorCode.NOT_FOUND;
        String instance = path instanceof String uri ? uri : request.getRequestURI();
        return ResponseEntity.status(code.status()).body(Problems.of(code, code.title(), List.of(), instance));
    }
}
