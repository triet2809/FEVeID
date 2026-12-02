package feveid.dashboard.dto;

import feveid.point.dto.LeaderboardEntryResponse;
import io.swagger.v3.oas.annotations.media.Schema;

import java.util.List;

// Dashboard toàn CLB cho HR/BCN (requirements.md 10 – HR, BCN). Các số liệu tuyển CTV, Ticket
// sẽ thêm khi có module đó
public record ClubDashboardResponse(
        // Mọi hồ sơ thành viên, kể cả đã bị loại (xem byStatus để tách)
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED) long totalMembers,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED) List<MemberStatusCount> byStatus,
        // Mọi ban (kể cả ban chưa có ai), xếp theo tên
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED) List<DepartmentCount> byDepartment,
        // Người chưa bị loại mà chưa thuộc ban nào
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED) long withoutDepartment,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED) long totalDepartments,
        // Sự kiện đã công bố (không tính bản nháp và sự kiện đã hủy)
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED) long publishedEvents,
        // Gần nhất trước
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED) List<DashboardEvent> ongoingEvents,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED) List<DashboardEvent> upcomingEvents,
        String currentTermName,
        // 5 người nhiều điểm nhất kỳ hiện tại (bảng xếp hạng 15.6); rỗng khi không có kỳ hiện tại
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED) List<LeaderboardEntryResponse> topMembers,
        // Event Proposal chờ duyệt (SUBMITTED + UNDER_REVIEW, Bài 19). Frontend chỉ hiện cho BCN
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED) long pendingProposals
) {
    @Schema(name = "DashboardDepartmentCount")
    public record DepartmentCount(
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) Long departmentId,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) String departmentName,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) long memberCount
    ) {
    }
}
