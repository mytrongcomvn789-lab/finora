package vn.finora.common.error;

import java.time.Duration;

/** Vượt giới hạn số lần thử; response kèm header {@code Retry-After}. */
public class RateLimitedException extends ApiException {

    private static final long serialVersionUID = 1L;

    private final long retryAfterSeconds;

    public RateLimitedException(Duration wait) {
        this(Math.max(1, wait.plusNanos(999_999_999).toSeconds()));
    }

    private RateLimitedException(long retryAfterSeconds) {
        super(ErrorCode.RATE_LIMITED, "Bạn đã thử quá nhiều lần. Vui lòng thử lại sau " + describe(retryAfterSeconds) + ".");
        this.retryAfterSeconds = retryAfterSeconds;
    }

    public long retryAfterSeconds() {
        return retryAfterSeconds;
    }

    private static String describe(long seconds) {
        return seconds < 60 ? seconds + " giây" : Math.ceilDiv(seconds, 60) + " phút";
    }
}
