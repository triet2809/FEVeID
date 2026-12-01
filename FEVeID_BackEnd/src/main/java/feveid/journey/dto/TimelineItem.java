package feveid.journey.dto;

import feveid.department.enums.DepartmentPosition;
import feveid.journey.enums.TimelineKind;
import feveid.point.enums.PointTransactionType;
import io.swagger.v3.oas.annotations.media.Schema;

import java.time.LocalDate;

// Một mốc trên timeline Personal Journey. Chỉ các field ứng với kind có giá trị, còn lại null
// (vd EVENT có eventId/eventName/eventRole/points). Frontend tự ghép câu hiển thị từ các field này.
// Ngày tính theo giờ Việt Nam
@Schema(name = "JourneyTimelineItem")
public record TimelineItem(
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED) TimelineKind kind,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED) LocalDate date,
        // DEPARTMENT_JOINED / DEPARTMENT_LEFT
        String departmentName,
        DepartmentPosition position,
        // STATUS_CHANGED / ROLE_CHANGED: tên enum (vd "CTV" -> "ACTIVE", "MEMBER" -> "HR")
        String fromValue,
        String toValue,
        // EVENT
        Long eventId,
        String eventName,
        PointTransactionType eventRole,
        Integer points
) {
    // Các hàm tạo nhanh: JourneyTimeline.build chỉ cần quyết định "mốc nào, ngày nào"

    public static TimelineItem joined(LocalDate date) {
        return new TimelineItem(TimelineKind.JOINED, date, null, null, null, null, null, null, null, null);
    }

    public static TimelineItem departmentJoined(JourneyResponse.DepartmentStint stint) {
        return new TimelineItem(TimelineKind.DEPARTMENT_JOINED, stint.startDate(),
                stint.departmentName(), stint.position(), null, null, null, null, null, null);
    }

    // Gọi khi stint.endDate() khác null
    public static TimelineItem departmentLeft(JourneyResponse.DepartmentStint stint) {
        return new TimelineItem(TimelineKind.DEPARTMENT_LEFT, stint.endDate(),
                stint.departmentName(), stint.position(), null, null, null, null, null, null);
    }

    // date: ngày (giờ VN) của change.changedAt(), người gọi tự đổi từ Instant sang LocalDate
    public static TimelineItem changed(JourneyResponse.ChangeEntry change, LocalDate date) {
        TimelineKind kind = switch (change.type()) {
            case ROLE -> TimelineKind.ROLE_CHANGED;
            case STATUS -> TimelineKind.STATUS_CHANGED;
        };
        return new TimelineItem(kind, date, null, null, change.fromValue(), change.toValue(), null, null, null, null);
    }

    // date: ngày (giờ VN) của event.endedAt()
    public static TimelineItem event(JourneyResponse.EventEntry event, LocalDate date) {
        return new TimelineItem(TimelineKind.EVENT, date, null, null, null, null,
                event.eventId(), event.eventName(), event.role(), event.points());
    }
}
