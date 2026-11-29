package feveid.member.dto;

import feveid.account.enums.AccountRole;
import jakarta.validation.constraints.NotNull;

// Role toàn CLB (MEMBER/HR/PRESIDENT), khác chức vụ trong ban (DepartmentPosition)
public record ChangeMemberRoleRequest(
        @NotNull
        AccountRole role
) {
}
