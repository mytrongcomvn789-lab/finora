package vn.finora.common.error;

import java.net.URI;
import java.util.List;
import org.slf4j.MDC;
import org.springframework.http.ProblemDetail;
import vn.finora.common.web.TraceIdFilter;

/** Nơi duy nhất dựng {@link ProblemDetail}, để mọi lỗi có cùng định dạng. */
public final class Problems {

    private Problems() {
    }

    public static ProblemDetail of(ErrorCode code, String detail, List<FieldProblem> errors, String path) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(code.status(), detail);
        problem.setType(code.type());
        problem.setTitle(code.title());
        problem.setInstance(URI.create(path));
        problem.setProperty("code", code.name());
        problem.setProperty("errors", errors);
        problem.setProperty("traceId", MDC.get(TraceIdFilter.TRACE_ID));
        return problem;
    }
}
