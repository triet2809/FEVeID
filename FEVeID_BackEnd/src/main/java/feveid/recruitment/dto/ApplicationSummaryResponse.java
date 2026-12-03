package feveid.recruitment.dto;

import feveid.recruitment.entity.RecruitmentApplication;
import feveid.recruitment.enums.ApplicationStatus;
import io.swagger.v3.oas.annotations.media.Schema;

import java.time.Instant;

// Một dòng trong danh sách ứng viên
public record ApplicationSummaryResponse(
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED) Long id,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED) String fullName,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED) String email,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED) String phone,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED) String school,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED) Long departmentId,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED) String departmentName,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED) ApplicationStatus status,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED) Instant createdAt
) {
    public static ApplicationSummaryResponse from(RecruitmentApplication a) {
        return new ApplicationSummaryResponse(a.getId(), a.getFullName(), a.getEmail(), a.getPhone(), a.getSchool(),
                a.getDepartment().getId(), a.getDepartment().getName(), a.getStatus(), a.getCreatedAt());
    }
}
