package vn.finora.notification.service;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;
import org.springframework.scheduling.annotation.Async;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;
import vn.finora.config.AsyncConfig;

/**
 * Nhận event khi nghiệp vụ đã commit, chạy ở luồng nền trong transaction riêng. Không chạy trên luồng của request: lúc đó
 * request vẫn giữ kết nối database, xin thêm kết nối thứ hai có thể làm cả ứng dụng chờ nhau khi đông request.
 * Lỗi chỉ được ghi log, không ảnh hưởng nghiệp vụ.
 */
@Target(ElementType.METHOD)
@Retention(RetentionPolicy.RUNTIME)
@Async(AsyncConfig.NOTIFICATION_EXECUTOR)
@TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
@Transactional(propagation = Propagation.REQUIRES_NEW)
@interface AfterCommitListener {
}
