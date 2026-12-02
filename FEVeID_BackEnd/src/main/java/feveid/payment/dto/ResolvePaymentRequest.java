package feveid.payment.dto;

import feveid.payment.enums.PaymentResolution;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

// HR ghi lại cách xử lý một giao dịch cần đối soát (Bài 18.4)
public record ResolvePaymentRequest(
        @NotNull(message = "Chọn cách xử lý")
        PaymentResolution resolution,

        // Chỉ dùng khi resolution = CONFIRMED_REGISTRATION: mã FEV... của đăng ký cần xác nhận (không phân biệt hoa
        // thường). Hỏi người chuyển tiền, hoặc xem ở danh sách đăng ký của sự kiện
        @Size(max = 20, message = "Mã thanh toán tối đa 20 ký tự")
        String paymentCode,

        @NotBlank(message = "Nhập ghi chú (ai chuyển, đã hoàn qua đâu...)")
        @Size(max = 500, message = "Ghi chú tối đa 500 ký tự")
        String note
) {
}
