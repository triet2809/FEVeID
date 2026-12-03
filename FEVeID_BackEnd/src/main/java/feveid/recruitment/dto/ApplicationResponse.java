package feveid.recruitment.dto;

import feveid.recruitment.entity.RecruitmentApplication;
import feveid.recruitment.enums.ApplicationStatus;
import io.swagger.v3.oas.annotations.media.Schema;

import java.time.Instant;

// Chi tiết hồ sơ ứng viên
public record ApplicationResponse(
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED) Long id,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED) Long roundId,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED) String roundName,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED) Long departmentId,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED) String departmentName,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED) String fullName,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED) String email,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED) String phone,
        String studentCode,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED) String school,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED) String major,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED) String cohort,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED) String introduction,
        String cvUrl,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED) ApplicationStatus status,
        String note,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED) Instant createdAt,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED) Instant updatedAt,
        // true = người xem là HR/BCN, được đổi trạng thái (Trưởng/Phó ban chỉ xem)
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED) boolean manageable
) {
    public static ApplicationResponse from(RecruitmentApplication a, boolean manageable) {
        return new ApplicationResponse(a.getId(), a.getRound().getId(), a.getRound().getName(),
                a.getDepartment().getId(), a.getDepartment().getName(), a.getFullName(), a.getEmail(), a.getPhone(),
                a.getStudentCode(), a.getSchool(), a.getMajor(), a.getCohort(), a.getIntroduction(), a.getCvUrl(),
                a.getStatus(), a.getNote(), a.getCreatedAt(), a.getUpdatedAt(), manageable);
    }
}
