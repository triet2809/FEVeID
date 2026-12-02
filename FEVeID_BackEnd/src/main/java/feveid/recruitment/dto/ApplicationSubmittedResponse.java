package feveid.recruitment.dto;

import io.swagger.v3.oas.annotations.media.Schema;

// Trả cho khách sau khi nộp: chỉ đủ để hiện lời xác nhận, không có id (khách không xem lại đơn được)
public record ApplicationSubmittedResponse(
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED) String roundName,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED) String departmentName,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED) String email
) {
}
