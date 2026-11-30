package feveid.shop.controller;

import feveid.shop.dto.RedemptionResponse;
import feveid.shop.enums.RedemptionStatus;
import feveid.shop.service.RedemptionManagementService;
import feveid.shop.service.RedemptionManagementService.CsvExport;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.nio.charset.StandardCharsets;
import java.util.List;

// Đăng ký nhận quà cho HR/BCN: chuẩn bị quà + trao ở buổi tổng kết. Hủy giúp: POST /api/redemptions/{id}/cancel
@RestController
@RequiredArgsConstructor
@PreAuthorize("hasAnyRole('HR', 'PRESIDENT')")
@Tag(name = "Redemption management", description = "Danh sách đăng ký nhận quà, trao quà, xuất CSV (requirements.md 11.4)")
public class RedemptionManagementController {
    private final RedemptionManagementService redemptionManagementService;

    @GetMapping("/api/terms/{termId}/redemptions")
    @Operation(summary = "Đăng ký nhận quà của một kỳ",
            description = "Gom theo món, trong món xếp theo tên. Bỏ trống status = mọi trạng thái")
    public ResponseEntity<List<RedemptionResponse>> getTermRedemptions(
            @PathVariable Long termId, @RequestParam(required = false) RedemptionStatus status) {
        return ResponseEntity.ok(redemptionManagementService.getTermRedemptions(termId, status));
    }

    @PostMapping("/api/redemptions/{id}/deliver")
    @Operation(summary = "Đánh dấu đã trao quà", description = "Chỉ lượt RESERVED; không cần gian hàng còn mở. Đã trao/đã hủy -> 409")
    public ResponseEntity<RedemptionResponse> deliver(Authentication authentication, @PathVariable Long id) {
        return ResponseEntity.ok(redemptionManagementService.deliver(authentication.getName(), id));
    }

    // Không khai báo produces = "text/csv": khi lỗi (vd 404) GlobalExceptionHandler cần trả JSON,
    // khai báo rồi thì Spring không được trả kiểu khác -> lỗi 406/500 thay vì 404
    @GetMapping("/api/terms/{termId}/redemptions/export")
    @Operation(summary = "Xuất CSV để chuẩn bị quà", description = "Các lượt chờ nhận + đã trao (bỏ lượt đã hủy). Mở được bằng Excel")
    public ResponseEntity<byte[]> export(@PathVariable Long termId) {
        CsvExport export = redemptionManagementService.exportTermRedemptions(termId);
        return ResponseEntity.ok()
                .contentType(new MediaType("text", "csv", StandardCharsets.UTF_8))
                // attachment: trình duyệt tải file về thay vì hiện ra trang
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        ContentDisposition.attachment().filename(export.fileName()).build().toString())
                .body(export.content());
    }
}
