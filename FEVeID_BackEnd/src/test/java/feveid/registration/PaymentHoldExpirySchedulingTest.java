package feveid.registration;

import feveid.TestcontainersConfiguration;
import feveid.registration.service.PaymentHoldExpiryService;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import static org.mockito.Mockito.timeout;
import static org.mockito.Mockito.verify;

// Bài 18.3: thử phần "hẹn giờ" (SchedulingConfig + @Scheduled + đọc khoảng cách từ cấu hình), tách khỏi phần
// "làm gì" (PaymentHoldExpiryTest). Bật lại job, đặt khoảng cách 0,2 giây, thay service bằng mock rồi xem job có
// tự gọi nhiều lần không. Class này tạo một Spring context riêng (khác cấu hình) nên chạy lâu hơn vài giây
@SpringBootTest(properties = {
        "app.scheduling.enabled=true",
        "app.payment.expiry-check-interval=PT0.2S"
})
@Import(TestcontainersConfiguration.class)
@ActiveProfiles("test")
class PaymentHoldExpirySchedulingTest {

    @MockitoBean
    private PaymentHoldExpiryService paymentHoldExpiryService;

    @Test
    void jobRunsOnItsOwn_repeatedly_atTheConfiguredInterval() {
        // Không ai gọi job: nó phải tự chạy. 0,2 giây một lần -> trong 3 giây phải chạy ít nhất 3 lần.
        // Ghi cứng 1 phút trong code (không đọc cấu hình) thì chỉ chạy 1 lần -> đỏ
        verify(paymentHoldExpiryService, timeout(3000).atLeast(3)).expireOverdue();
    }
}
