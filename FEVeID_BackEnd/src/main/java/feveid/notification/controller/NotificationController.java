package feveid.notification.controller;

import feveid.notification.dto.CreateNotificationRequest;
import feveid.notification.dto.MarkReadRequest;
import feveid.notification.dto.NotificationPageResponse;
import feveid.notification.dto.SentNotificationResponse;
import feveid.notification.dto.UnreadCountResponse;
import feveid.notification.dto.UpdateNotificationRequest;
import feveid.notification.service.NotificationService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

// Thông báo (requirements.md 2.7, 3.2, 5.5, 8). Quyền đăng không dùng @PreAuthorize vì "Trưởng/Phó ban" là chức vụ
// trong ban, không phải role toàn CLB: service tự kiểm tra và trả 403 kèm lý do
@RestController
@RequestMapping("/api/notifications")
@RequiredArgsConstructor
@Tag(name = "Notification", description = "Thông báo (requirements.md 2.7, 3.2, 5.5, 8)")
public class NotificationController {
    private final NotificationService notificationService;

    // ---------- Mọi thành viên ----------

    @GetMapping("/me")
    @Operation(summary = "Hộp thư của tôi",
            description = "Mới nhất trước. unread=true chỉ lấy thông báo chưa đọc. page bắt đầu từ 0, size tối đa 100")
    public ResponseEntity<NotificationPageResponse> getMyNotifications(Authentication authentication,
                                                                       @RequestParam(defaultValue = "false") boolean unread,
                                                                       @RequestParam(defaultValue = "0") int page,
                                                                       @RequestParam(defaultValue = "20") int size) {
        return ResponseEntity.ok(notificationService.getMyNotifications(authentication.getName(), unread, page, size));
    }

    @GetMapping("/me/unread-count")
    @Operation(summary = "Số thông báo chưa đọc của tôi")
    public ResponseEntity<UnreadCountResponse> getMyUnreadCount(Authentication authentication) {
        return ResponseEntity.ok(notificationService.getMyUnreadCount(authentication.getName()));
    }

    @PatchMapping("/{id}/read")
    @Operation(summary = "Đánh dấu đã đọc / chưa đọc",
            description = "read=true đã đọc, read=false chưa đọc. Thông báo không gửi cho mình → 404")
    public ResponseEntity<Void> markRead(Authentication authentication, @PathVariable Long id,
                                         @Valid @RequestBody MarkReadRequest request) {
        notificationService.markRead(authentication.getName(), id, request.read());
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/me/read-all")
    @Operation(summary = "Đánh dấu đã đọc tất cả")
    public ResponseEntity<Void> markAllRead(Authentication authentication) {
        notificationService.markAllRead(authentication.getName());
        return ResponseEntity.noContent().build();
    }

    // ---------- Người đăng (BCN, Trưởng/Phó ban) ----------

    @PostMapping
    @Operation(summary = "Đăng thông báo",
            description = "BCN: scope CLUB, hoặc DEPARTMENT cho một hay nhiều ban. Trưởng/Phó ban: chỉ DEPARTMENT cho đúng ban của mình. "
                    + "Người nhận được chốt ngay lúc đăng")
    public ResponseEntity<SentNotificationResponse> create(Authentication authentication,
                                                           @Valid @RequestBody CreateNotificationRequest request) {
        return new ResponseEntity<>(notificationService.create(authentication.getName(), request), HttpStatus.CREATED);
    }

    @PutMapping("/{id}")
    @Operation(summary = "Sửa thông báo đã đăng",
            description = "Chỉ sửa tiêu đề, nội dung, đường dẫn, cờ quan trọng. Trưởng/Phó ban chỉ sửa của mình; "
                    + "thông báo do hệ thống gửi → 409")
    public ResponseEntity<SentNotificationResponse> update(Authentication authentication, @PathVariable Long id,
                                                           @Valid @RequestBody UpdateNotificationRequest request) {
        return ResponseEntity.ok(notificationService.update(authentication.getName(), id, request));
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Xóa thông báo đã đăng", description = "Xóa luôn khỏi hộp thư của mọi người nhận")
    public ResponseEntity<Void> delete(Authentication authentication, @PathVariable Long id) {
        notificationService.delete(authentication.getName(), id);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/sent")
    @Operation(summary = "Thông báo tôi đã đăng",
            description = "Kèm số người nhận và số người đã đọc. BCN thấy mọi thông báo do người đăng (không gồm thông báo hệ thống)")
    public ResponseEntity<List<SentNotificationResponse>> getSent(Authentication authentication) {
        return ResponseEntity.ok(notificationService.getSent(authentication.getName()));
    }
}
