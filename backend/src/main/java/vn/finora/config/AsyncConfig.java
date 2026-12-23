package vn.finora.config;

import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableAsync;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;

@Configuration(proxyBeanMethods = false)
@EnableAsync
@EnableScheduling
@EnableConfigurationProperties(MailProperties.class)
public class AsyncConfig {

    public static final String MAIL_EXECUTOR = "mailExecutor";
    public static final String NOTIFICATION_EXECUTOR = "notificationExecutor";

    private static final Logger log = LoggerFactory.getLogger(AsyncConfig.class);

    /** Hàng đợi có giới hạn: máy chủ mail chậm thì bỏ bớt thư, không để đầy bộ nhớ hay làm request lỗi. */
    @Bean(name = MAIL_EXECUTOR, defaultCandidate = false)
    ThreadPoolTaskExecutor mailExecutor() {
        return executor("mail-", 2, 100, "Hàng đợi gửi email đã đầy, bỏ qua một yêu cầu");
    }

    /** Một luồng: chỉ dùng thêm một kết nối database, và thông báo được ghi theo đúng thứ tự sự việc. */
    @Bean(name = NOTIFICATION_EXECUTOR, defaultCandidate = false)
    ThreadPoolTaskExecutor notificationExecutor() {
        return executor("notification-", 1, 10_000, "Hàng đợi thông báo đã đầy, bỏ qua một thông báo");
    }

    private static ThreadPoolTaskExecutor executor(String prefix, int threads, int capacity, String overflowMessage) {
        ThreadPoolTaskExecutor executor = new ThreadPoolTaskExecutor();
        executor.setThreadNamePrefix(prefix);
        executor.setCorePoolSize(threads);
        executor.setMaxPoolSize(threads);
        executor.setQueueCapacity(capacity);
        executor.setRejectedExecutionHandler((task, pool) -> log.error(overflowMessage));
        executor.setWaitForTasksToCompleteOnShutdown(true);
        executor.setAwaitTerminationSeconds(20);
        executor.setTaskDecorator(AsyncConfig::withLogContext);
        return executor;
    }

    /** Giữ traceId của request trong log của luồng nền. */
    private static Runnable withLogContext(Runnable task) {
        Map<String, String> context = MDC.getCopyOfContextMap();
        return () -> {
            if (context != null) {
                MDC.setContextMap(context);
            }
            try {
                task.run();
            } finally {
                MDC.clear();
            }
        };
    }
}
