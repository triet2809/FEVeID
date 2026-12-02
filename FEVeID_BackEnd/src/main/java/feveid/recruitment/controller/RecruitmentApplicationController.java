package feveid.recruitment.controller;

import feveid.recruitment.dto.ApplicationResponse;
import feveid.recruitment.dto.ApplicationStatusRequest;
import feveid.recruitment.dto.ApplicationSummaryResponse;
import feveid.recruitment.enums.ApplicationStatus;
import feveid.recruitment.service.RecruitmentApplicationService;
import feveid.recruitment.service.RecruitmentApplicationService.CsvExport;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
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

// Xem đơn: HR/BCN mọi ban, Trưởng/Phó ban chỉ ban mình (service lọc). Đổi trạng thái: chỉ HR/BCN
@RestController
@RequiredArgsConstructor
@Tag(name = "Recruitment", description = "Tuyển cộng tác viên (requirements.md 1, 4.2)")
public class RecruitmentApplicationController {
    private static final String CAN_VIEW =
            "hasAnyRole('HR', 'PRESIDENT') or @departmentAccess.isManager(authentication.name)";

    private final RecruitmentApplicationService applicationService;

    @GetMapping("/api/recruitment/rounds/{roundId}/applications")
    @PreAuthorize(CAN_VIEW)
    @Operation(summary = "Danh sách ứng viên của một đợt",
            description = "Mới nộp trước. Bỏ trống departmentId/status = không lọc. Trưởng/Phó ban: mặc định ban "
                    + "mình, chọn ban khác -> 403")
    public ResponseEntity<List<ApplicationSummaryResponse>> getApplications(
            Authentication authentication, @PathVariable Long roundId,
            @RequestParam(required = false) Long departmentId,
            @RequestParam(required = false) ApplicationStatus status) {
        return ResponseEntity.ok(
                applicationService.getApplications(authentication.getName(), roundId, departmentId, status));
    }

    // Không khai báo produces = "text/csv", lý do như RedemptionManagementController.export
    @GetMapping("/api/recruitment/rounds/{roundId}/applications/export")
    @PreAuthorize(CAN_VIEW)
    @Operation(summary = "Xuất CSV danh sách ứng viên", description = "Cùng bộ lọc với danh sách. Mở được bằng Excel")
    public ResponseEntity<byte[]> export(Authentication authentication, @PathVariable Long roundId,
                                         @RequestParam(required = false) Long departmentId,
                                         @RequestParam(required = false) ApplicationStatus status) {
        CsvExport export = applicationService.export(authentication.getName(), roundId, departmentId, status);
        return ResponseEntity.ok()
                .contentType(new MediaType("text", "csv", StandardCharsets.UTF_8))
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        ContentDisposition.attachment().filename(export.fileName()).build().toString())
                .body(export.content());
    }

    @GetMapping("/api/recruitment/applications/{id}")
    @PreAuthorize(CAN_VIEW)
    @Operation(summary = "Chi tiết hồ sơ ứng viên", description = "Đơn vào ban khác (với Trưởng/Phó ban) -> 404")
    public ResponseEntity<ApplicationResponse> getApplication(Authentication authentication, @PathVariable Long id) {
        return ResponseEntity.ok(applicationService.getApplication(authentication.getName(), id));
    }

    @PatchMapping("/api/recruitment/applications/{id}/status")
    @PreAuthorize("hasAnyRole('HR', 'PRESIDENT')")
    @Operation(summary = "Đổi trạng thái đơn",
            description = "APPLIED -> SCREENING -> INTERVIEW -> PASSED, hoặc REJECTED trước khi có kết quả. Được bỏ "
                    + "qua vòng, không lùi; PASSED/REJECTED thì khóa (409). Giữ nguyên status = chỉ sửa ghi chú")
    public ResponseEntity<ApplicationResponse> changeStatus(@PathVariable Long id,
                                                            @Valid @RequestBody ApplicationStatusRequest request) {
        return ResponseEntity.ok(applicationService.changeStatus(id, request));
    }
}
