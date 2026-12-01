package feveid.dashboard.dto;

import feveid.department.enums.DepartmentPosition;
import feveid.journey.dto.TimelineItem;
import io.swagger.v3.oas.annotations.media.Schema;

import java.util.List;

// Dashboard của mọi thành viên (requirements.md 10 – Member). Số danh hiệu chưa có (Bài 21)
public record MyDashboardResponse(
        // Ban đang ở; null khi chưa vào ban nào. Frontend dựa vào position để hiện thêm dashboard ban
        CurrentDepartment department,
        // Số sự kiện đã tham gia = số dòng điểm sự kiện (chỉ sự kiện đã chốt), chia theo vai trò
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED) int eventsJoined,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED) int organized,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED) int supported,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED) int attended,
        // null khi hôm nay nằm giữa 2 kỳ; khi đó termPoints = 0
        String currentTermName,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED) long termPoints,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED) long lifetimePoints,
        // Sự kiện sắp/đang diễn ra mà mình đang có đăng ký còn hiệu lực, gần nhất trước
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED) List<DashboardEvent> upcomingEvents,
        // 5 mốc mới nhất của Personal Journey, mới nhất trước
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED) List<TimelineItem> recentActivities
) {
    @Schema(name = "DashboardCurrentDepartment")
    public record CurrentDepartment(
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) Long departmentId,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) String departmentName,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) DepartmentPosition position
    ) {
    }
}
