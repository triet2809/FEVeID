package feveid.common.config;

import lombok.extern.slf4j.Slf4j;
import org.springframework.aop.interceptor.AsyncUncaughtExceptionHandler;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.AsyncConfigurer;
import org.springframework.scheduling.annotation.EnableAsync;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;

import java.util.concurrent.Executor;

// Bật @Async (Bài 17.4). Hàm gắn @Async("mailExecutor") chạy trên luồng riêng của pool dưới đây:
// request trả kết quả ngay, việc chậm (gửi email) làm phía sau
@Slf4j
@EnableAsync
@Configuration
public class AsyncConfig implements AsyncConfigurer {

    public static final String MAIL_EXECUTOR = "mailExecutor";

    // 1 luồng: gửi lần lượt từng thư, nhẹ nhàng với giới hạn của Gmail (~500 thư/ngày, gửi dồn dễ bị chặn).
    // Hàng đợi 1000 việc; đầy thì việc mới bị từ chối (ghi log ở chỗ gọi) thay vì ăn hết bộ nhớ.
    // Tắt app khi còn thư trong hàng đợi thì chờ tối đa 30 giây cho gửi nốt
    @Bean(MAIL_EXECUTOR)
    public ThreadPoolTaskExecutor mailExecutor() {
        ThreadPoolTaskExecutor executor = new ThreadPoolTaskExecutor();
        executor.setCorePoolSize(1);
        executor.setMaxPoolSize(1);
        executor.setQueueCapacity(1000);
        executor.setThreadNamePrefix("mail-");
        executor.setWaitForTasksToCompleteOnShutdown(true);
        executor.setAwaitTerminationSeconds(30);
        return executor;
    }

    // Executor mặc định cho @Async không ghi tên: dùng luôn pool mail (hiện chỉ email dùng @Async)
    @Override
    public Executor getAsyncExecutor() {
        return mailExecutor();
    }

    // Lỗi trong hàm @Async trả void không về tới ai (request đã trả xong) → ít nhất phải ghi log
    @Override
    public AsyncUncaughtExceptionHandler getAsyncUncaughtExceptionHandler() {
        return (ex, method, params) -> log.error("Lỗi trong việc chạy nền {}", method.getName(), ex);
    }
}
