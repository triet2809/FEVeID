package feveid.notification.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;

import java.io.Serializable;

// Khóa ghép (notification_id, member_id)
@Embeddable
public record NotificationRecipientId(
        @Column(name = "notification_id") Long notificationId,
        @Column(name = "member_id") Long memberId
) implements Serializable {
}
