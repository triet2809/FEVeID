package feveid.department.dto;

import feveid.department.entity.Department;
import io.swagger.v3.oas.annotations.media.Schema;

public record DepartmentResponse(
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED) Long id,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED) String name,
        String description
) {
    public static DepartmentResponse from(Department department) {
        return new DepartmentResponse(department.getId(), department.getName(), department.getDescription());
    }
}
