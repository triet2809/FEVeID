package feveid.journey.dto;

import feveid.account.enums.AccountRole;
import feveid.department.enums.DepartmentPosition;
import feveid.member.enums.MemberChangeType;
import feveid.member.enums.MemberStatus;
import feveid.point.enums.PointTransactionType;
import io.swagger.v3.oas.annotations.media.Schema;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

// Personal Journey của một thành viên (requirements.md 2.3). Các danh sách giữ dữ liệu gốc theo từng mục;
// timeline là các mốc của cả 4 nguồn gộp lại, cũ nhất trước (JourneyTimeline.build)
public record JourneyResponse(
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED) Long memberId,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED) String fullName,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED) LocalDate joinedAt,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED) AccountRole role,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED) MemberStatus memberStatus,
        // Lịch sử các ban, cũ nhất trước; endDate null = đang ở ban này
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED) List<DepartmentStint> departments,
        // Lịch sử vai trò / trạng thái, cũ nhất trước (gồm cả giá trị ban đầu: fromValue null)
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED) List<ChangeEntry> changes,
        // Sự kiện đã tham gia (đã chốt), cũ nhất trước
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED) List<EventEntry> events,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED) List<TimelineItem> timeline
) {
    // Tên trong OpenAPI đặt rõ (mặc định springdoc lấy tên record lồng, vd "ChangeEntry", dễ trùng về sau)
    @Schema(name = "JourneyDepartmentStint")
    public record DepartmentStint(
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) Long departmentId,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) String departmentName,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) DepartmentPosition position,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) LocalDate startDate,
            LocalDate endDate
    ) {
    }

    @Schema(name = "JourneyChange")
    public record ChangeEntry(
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) MemberChangeType type,
            // null = giá trị ban đầu lúc tạo tài khoản
            String fromValue,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) String toValue,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) Instant changedAt,
            // null = hệ thống
            String changedByName
    ) {
    }

    @Schema(name = "JourneyEvent")
    public record EventEntry(
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) Long eventId,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) String eventName,
            // ORGANIZE / SUPPORT / ATTEND: vai trò trong sự kiện
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) PointTransactionType role,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) int points,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) String termName,
            // Lúc sự kiện kết thúc (giai đoạn COMPLETED); không có lịch thì lúc chốt
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) Instant endedAt
    ) {
    }
}
