package feveid.dashboard.dto;

import feveid.event.entity.Event;
import feveid.event.enums.EventStatus;
import feveid.event.enums.PhaseKind;
import feveid.event.schedule.CurrentStatus;
import io.swagger.v3.oas.annotations.media.Schema;

import java.time.Instant;

// Một sự kiện trên dashboard (sắp / đang diễn ra). Chỉ sự kiện đã công bố mới lên đây, mà công bố bắt buộc
// có lịch → luôn có startsAt/endsAt
public record DashboardEvent(
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED) Long id,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED) String name,
        String location,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED) EventStatus status,
        // Tên giai đoạn hiện tại (HR/BCN tự đặt, vd "Mở check-in")
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED) String phaseName,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED) Instant startsAt,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED) Instant endsAt
) {
    public static DashboardEvent from(Event event, CurrentStatus current) {
        return new DashboardEvent(
                event.getId(),
                event.getName(),
                event.getLocation(),
                current.status(),
                current.phaseName(),
                event.firstStartOf(PhaseKind.ONGOING),
                event.firstStartOf(PhaseKind.COMPLETED));
    }
}
