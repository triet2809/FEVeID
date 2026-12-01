package feveid.dashboard.controller;

import feveid.dashboard.dto.ClubDashboardResponse;
import feveid.dashboard.dto.DepartmentDashboardResponse;
import feveid.dashboard.dto.MyDashboardResponse;
import feveid.dashboard.service.DashboardService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/dashboard")
@RequiredArgsConstructor
@Tag(name = "Dashboard", description = "Số liệu tổng quan theo vai trò (requirements.md 10)")
public class DashboardController {
    private final DashboardService dashboardService;

    @GetMapping("/me")
    @Operation(summary = "Dashboard của tôi",
            description = "Ban hiện tại, số sự kiện đã tham gia, điểm, sự kiện sắp tới đã đăng ký, hoạt động gần đây")
    public ResponseEntity<MyDashboardResponse> getMyDashboard(Authentication authentication) {
        return ResponseEntity.ok(dashboardService.getMyDashboard(authentication.getName()));
    }

    // Không dùng @PreAuthorize: "là Trưởng/Phó ban" là chức vụ trong ban, không phải role toàn CLB.
    // Service tự kiểm tra và trả 403 kèm lý do
    @GetMapping("/department")
    @Operation(summary = "Dashboard ban tôi quản lý", description = "Chỉ Trưởng ban / Phó ban, cho ban của mình")
    public ResponseEntity<DepartmentDashboardResponse> getMyDepartmentDashboard(Authentication authentication) {
        return ResponseEntity.ok(dashboardService.getMyDepartmentDashboard(authentication.getName()));
    }

    @GetMapping("/club")
    @PreAuthorize("hasAnyRole('HR', 'PRESIDENT')")
    @Operation(summary = "Dashboard toàn CLB")
    public ResponseEntity<ClubDashboardResponse> getClubDashboard() {
        return ResponseEntity.ok(dashboardService.getClubDashboard());
    }
}
