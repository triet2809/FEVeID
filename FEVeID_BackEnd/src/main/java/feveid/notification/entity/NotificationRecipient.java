package feveid.notification.entity;

import jakarta.persistence.*;
import lombok.*;

import java.time.Instant;

// Một người nhận một thông báo; readAt null = chưa đọc. Dòng được tạo hàng loạt bằng INSERT ... SELECT
// (NotificationRecipientRepository), entity này để đọc và đổi trạng thái đã đọc
@Getter
@Setter
@Entity
@Table(name = "notification_recipients")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class NotificationRecipient {
    @EmbeddedId
    private NotificationRecipientId id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @MapsId("notificationId")
    @JoinColumn(name = "notification_id")
    private Notification notification;

    @Column(name = "read_at")
    private Instant readAt;

    public boolean isRead() {
        return readAt != null;
    }
}
