package feveid.event.dto;

import feveid.event.enums.EventVisibility;
import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

import java.time.Instant;

// Thông tin chung của sự kiện (không gồm lịch giai đoạn, banner và trạng thái: mỗi thứ có API riêng)
public record EventRequest(
        @Size(max = 200)
        @NotBlank
        String name,

        @Size(max = 5000)
        String description,

        @Size(max = 300)
        String location,

        @NotNull
        EventVisibility visibility,

        // Chỉ dùng cho INTERNAL: có hiện cho khách xem không. null = không. PUBLIC thì luôn hiện
        Boolean publiclyListed,

        // null = không giới hạn
        @Positive
        Integer capacity,

        // Nhận dạng ISO có múi giờ, vd "2026-12-01T08:00:00+07:00" hoặc "2026-12-01T01:00:00Z"
        Instant registrationOpensAt,
        Instant registrationClosesAt,

        // Người phụ trách, có thể gán sau (BCN chọn leader khi đã có team)
        Long ownerMemberId,

        // Giá vé theo đồng (Bài 18.1). Không gửi / 0 = miễn phí. Trần 10 triệu chặn gõ thừa số 0
        @PositiveOrZero
        @Max(10_000_000)
        Long price
) {
    public EventRequest {
        if (name != null) {
            name = name.trim();
        }
        // Long chứ không phải long: field nguyên thủy mà body không gửi thì Jackson 3 trả 400 (gotcha 17.2)
        if (price == null) {
            price = 0L;
        }
    }

    // @JsonIgnore: đây là luật kiểm tra, không phải dữ liệu -> không hiện thành field trong OpenAPI/kiểu TS
    @JsonIgnore
    @AssertTrue(message = "Phải nhập cả giờ mở và giờ đóng đăng ký, hoặc để trống cả hai")
    public boolean isRegistrationWindowComplete() {
        return (registrationOpensAt == null) == (registrationClosesAt == null);
    }

    @JsonIgnore
    @AssertTrue(message = "Giờ đóng đăng ký phải sau giờ mở đăng ký")
    public boolean isRegistrationWindowOrdered() {
        if (registrationOpensAt == null || registrationClosesAt == null) {
            return true;
        }
        return registrationClosesAt.isAfter(registrationOpensAt);
    }
}
