package feveid.notification.dto;

import jakarta.validation.constraints.NotNull;

// true = đánh dấu đã đọc, false = đánh dấu chưa đọc (requirements.md 2.7)
public record MarkReadRequest(
        @NotNull(message = "Chọn đã đọc hay chưa đọc")
        Boolean read
) {
}
