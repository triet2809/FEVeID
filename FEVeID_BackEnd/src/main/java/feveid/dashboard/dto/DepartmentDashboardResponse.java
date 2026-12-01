package feveid.dashboard.dto;

import feveid.point.enums.PointTransactionType;
import io.swagger.v3.oas.annotations.media.Schema;

import java.time.Instant;
import java.util.List;

// Dashboard của Trưởng/Phó ban cho ban mình (requirements.md 10 – Ban Điều Hành)
public record DepartmentDashboardResponse(
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED) Long departmentId,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED) String departmentName,
        // Người đang ở ban (kể cả mình)
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED) long totalMembers,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED) List<MemberStatusCount> byStatus,
        // null khi hôm nay nằm giữa 2 kỳ; khi đó membersInEvents = 0
        String currentTermName,
        // Số người trong ban đã tham gia ít nhất 1 sự kiện đã chốt của kỳ hiện tại
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED) long membersInEvents,
        // 10 lần tham gia sự kiện mới ghi nhận nhất của những người đang ở ban, mới nhất trước
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED) List<Activity> recentActivities
) {
    @Schema(name = "DepartmentActivity")
    public record Activity(
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) Long memberId,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) String memberName,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) Long eventId,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) String eventName,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) PointTransactionType role,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) int points,
            // Lúc ghi điểm = lúc chốt sự kiện
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) Instant recordedAt
    ) {
    }
}
