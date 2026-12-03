package feveid.recruitment.dto;

import feveid.recruitment.enums.ApplicationStatus;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

// HR/BCN đổi trạng thái đơn. note GHI ĐÈ ghi chú cũ (form điền sẵn ghi chú hiện tại), để trống = xóa ghi chú
public record ApplicationStatusRequest(
        @NotNull(message = "Chọn trạng thái")
        ApplicationStatus status,

        @Size(max = 2000, message = "Ghi chú tối đa 2000 ký tự")
        String note
) {
    public ApplicationStatusRequest {
        note = note == null || note.isBlank() ? null : note.trim();
    }
}
