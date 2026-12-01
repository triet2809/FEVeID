package feveid.notification.email;

import org.junit.jupiter.api.Test;
import org.springframework.core.task.TaskRejectedException;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

// Người nghe email, thử riêng bằng mock (không Spring, không DB): bật/tắt và không để lỗi lọt ra ngoài.
// Phần "chạy sau commit" và "chạy nền" thử ở NotificationEmailTest (cần Spring thật)
class NotificationEmailListenerTest {

    private final NotificationMailer mailer = mock(NotificationMailer.class);

    @Test
    void disabled_doesNotSend() {
        listener(false).onImportantNotification(new ImportantNotificationCreatedEvent(7L));

        verify(mailer, never()).sendToRecipients(anyLong());
    }

    @Test
    void enabled_handsTheNotificationToTheMailer() {
        listener(true).onImportantNotification(new ImportantNotificationCreatedEvent(7L));

        verify(mailer).sendToRecipients(7L);
    }

    // Hàng đợi gửi mail đầy → Spring ném TaskRejectedException ngay lúc gọi hàm @Async. Lúc này dữ liệu ĐÃ commit:
    // để lỗi bay ra thì người dùng nhận 500 dù thao tác của họ đã lưu xong → phải bắt lại và ghi log
    @Test
    void mailerRejects_listenerDoesNotThrow() {
        doThrow(new TaskRejectedException("hàng đợi đầy")).when(mailer).sendToRecipients(7L);

        assertThatCode(() -> listener(true).onImportantNotification(new ImportantNotificationCreatedEvent(7L)))
                .doesNotThrowAnyException();
    }

    private NotificationEmailListener listener(boolean enabled) {
        return new NotificationEmailListener(new MailSettings(enabled, "FEVeID <test@feveid.test>", "http://localhost:5173"),
                mailer);
    }
}
