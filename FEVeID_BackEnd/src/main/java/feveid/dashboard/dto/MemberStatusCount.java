package feveid.dashboard.dto;

import feveid.member.enums.MemberStatus;
import io.swagger.v3.oas.annotations.media.Schema;

// Số thành viên của một trạng thái. Dashboard luôn trả đủ 4 trạng thái (kể cả 0) theo thứ tự khai báo enum
public record MemberStatusCount(
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED) MemberStatus status,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED) long count
) {
}
