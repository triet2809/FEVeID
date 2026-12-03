package feveid.department.dto;

import feveid.department.entity.DepartmentMembership;
import feveid.department.enums.DepartmentPosition;
import io.swagger.v3.oas.annotations.media.Schema;

import java.time.LocalDate;

public record MembershipResponse(
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED) Long memberId,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED) Long departmentId,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED) String departmentName,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED) DepartmentPosition position,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED) LocalDate startDate
) {
    public static MembershipResponse from(DepartmentMembership m) {
        return new MembershipResponse(
                m.getMember().getId(),
                m.getDepartment().getId(),
                m.getDepartment().getName(),
                m.getPosition(),
                m.getStartDate()
        );
    }

}
