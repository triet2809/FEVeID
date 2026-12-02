package feveid.common.config;

import org.springframework.boot.autoconfigure.condition.ConditionalOnBooleanProperty;
import org.springframework.context.annotation.Configuration;

// Bật các job chạy định kỳ (@Scheduled, Bài 18.3). Spring Boot tự tạo một bộ hẹn giờ (TaskScheduler) 1 luồng
// tên "scheduling-1": các job chạy lần lượt trên luồng đó, không chạy trên luồng của request.
// Tắt được bằng app.scheduling.enabled=false: test tắt để job không tự chạy chen vào giữa test
// (test gọi thẳng service với đồng hồ giả, chỉ PaymentHoldExpirySchedulingTest bật lại để thử hẹn giờ)
//
// TODO (chủ dự án viết, Bài 18.3): thêm annotation bật lập lịch của Spring. Thiếu nó thì mọi @Scheduled
// bị bỏ qua IM LẶNG: app vẫn chạy, không báo lỗi, chỉ là job không bao giờ chạy
@Configuration
@ConditionalOnBooleanProperty(name = "app.scheduling.enabled", matchIfMissing = true)
public class SchedulingConfig {
}
