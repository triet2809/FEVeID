package feveid.department.dto;

import feveid.department.entity.DepartmentMembership;
import feveid.department.enums.DepartmentPosition;
import io.swagger.v3.oas.annotations.media.Schema;

import java.time.LocalDate;

public record DepartmentMemberResponse(
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED) Long memberId,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED) String fullName,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED) String email,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED) DepartmentPosition position,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED) LocalDate startDate
) {
    public static DepartmentMemberResponse from(DepartmentMembership m) {
        return new DepartmentMemberResponse(
                m.getMember().getId(),
                m.getMember().getFullName(),
                m.getMember().getAccount().getEmail(),
                m.getPosition(),
                m.getStartDate()
        );
    }
}