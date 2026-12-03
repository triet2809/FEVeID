package feveid.department.dto;

import io.swagger.v3.oas.annotations.media.Schema;

// Một dòng ở trang "Các ban" (HR/BCN): thông tin ban + số thành viên hiện tại + trưởng ban
public record DepartmentOverviewResponse(
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED) Long id,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED) String name,
        String description,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED) long memberCount,
        // null = ban chưa có trưởng ban
        String leaderName
) {
}
