package feveid.recruitment.dto;

import feveid.department.entity.Department;
import feveid.recruitment.entity.RecruitmentRound;
import io.swagger.v3.oas.annotations.media.Schema;

import java.time.Instant;
import java.util.Comparator;
import java.util.List;

// Đợt tuyển cho trang quản lý (HR/BCN, Trưởng/Phó ban xem)
public record RoundResponse(
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED) Long id,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED) String name,
        String description,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED) Instant opensAt,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED) Instant closesAt,
        // HR đã bấm mở
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED) boolean open,
        // Đã mở và đang trong khung giờ nhận đơn
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED) boolean accepting,
        // Theo tên
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED) List<RoundDepartment> departments,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED) long applicationCount,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED) Instant createdAt
) {
    public static RoundResponse from(RecruitmentRound round, Instant now, long applicationCount) {
        return new RoundResponse(round.getId(), round.getName(), round.getDescription(), round.getOpensAt(),
                round.getClosesAt(), round.isOpen(), round.isAccepting(now), RoundDepartment.listOf(round),
                applicationCount, round.getCreatedAt());
    }

    @Schema(name = "RecruitmentDepartment")
    public record RoundDepartment(
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) Long id,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) String name
    ) {
        static List<RoundDepartment> listOf(RecruitmentRound round) {
            return round.getDepartments().stream()
                    .sorted(Comparator.comparing(Department::getName))
                    .map(d -> new RoundDepartment(d.getId(), d.getName()))
                    .toList();
        }
    }
}
