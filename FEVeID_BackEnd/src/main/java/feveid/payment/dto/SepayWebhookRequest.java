package feveid.payment.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

// Body SePay POST tới webhook (docs.sepay.vn/tich-hop-webhooks.html), vd:
// {"id": 92704, "gateway": "Vietcombank", "transactionDate": "2024-07-02 11:08:33", "accountNumber": "1017588888",
//  "subAccount": "", "code": null, "content": "FEV7K2QXM9A chuyen tien", "transferType": "in",
//  "description": "...", "transferAmount": 50000, "accumulated": 105000000, "referenceCode": "FT24012345678"}
// Chỉ khai báo field dùng tới; field lạ (accumulated, subAccount, ...) Jackson bỏ qua
public record SepayWebhookRequest(
        // Mã giao dịch phía SePay: gửi lại cùng giao dịch thì vẫn là id này -> dùng để chống xử lý 2 lần
        @NotNull Long id,
        String gateway,
        // Giờ VN, dạng "yyyy-MM-dd HH:mm:ss"
        String transactionDate,
        String accountNumber,
        // Mã SePay tự nhận ra theo cấu hình "tiền tố mã thanh toán" bên SePay. Không dựa vào: tự tìm trong content
        String code,
        String content,
        // "in" = tiền vào, "out" = tiền ra
        @NotBlank String transferType,
        // Luôn dương, chiều tiền nằm ở transferType
        @NotNull @Positive Long transferAmount,
        String referenceCode
) {
    public boolean isIncoming() {
        return "in".equalsIgnoreCase(transferType);
    }
}
