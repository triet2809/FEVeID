package feveid.recruitment.dto;

import feveid.recruitment.dto.RoundResponse.RoundDepartment;
import feveid.recruitment.entity.RecruitmentRound;
import io.swagger.v3.oas.annotations.media.Schema;

import java.time.Instant;
import java.util.List;

// Đợt đang mở cho trang công khai /recruitment: không có số đơn
public record PublicRoundResponse(
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED) Long id,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED) String name,
        String description,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED) Instant opensAt,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED) Instant closesAt,
        // false: chưa tới giờ mở đơn hoặc đã quá giờ đóng đơn
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED) boolean accepting,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED) List<RoundDepartment> departments
) {
    public static PublicRoundResponse from(RecruitmentRound round, Instant now) {
        return new PublicRoundResponse(round.getId(), round.getName(), round.getDescription(), round.getOpensAt(),
                round.getClosesAt(), round.isAccepting(now), RoundDepartment.listOf(round));
    }
}
