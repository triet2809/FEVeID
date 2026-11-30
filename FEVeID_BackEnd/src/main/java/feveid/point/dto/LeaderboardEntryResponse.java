package feveid.point.dto;

import io.swagger.v3.oas.annotations.media.Schema;

// Một dòng bảng xếp hạng (requirements.md 11.4). Cùng điểm thì cùng hạng: 10, 10, 8 -> hạng 1, 1, 3
public record LeaderboardEntryResponse(
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED) int rank,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED) Long memberId,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED) String fullName,
        String studentCode,
        // Điểm kiếm được (không trừ điểm đã đổi quà)
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED) long points
) {
}
