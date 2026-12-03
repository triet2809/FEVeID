package feveid.recruitment.controller;

import feveid.recruitment.dto.ApplicationRequest;
import feveid.recruitment.dto.ApplicationSubmittedResponse;
import feveid.recruitment.dto.PublicRoundResponse;
import feveid.recruitment.service.RecruitmentApplicationService;
import feveid.recruitment.service.RecruitmentRoundService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

// Trang tuyển CTV cho khách (requirements.md 1). SecurityConfig mở (permitAll) cho cả 2 API
@RestController
@RequestMapping("/api/public/recruitment")
@RequiredArgsConstructor
@Tag(name = "Recruitment", description = "Tuyển cộng tác viên (requirements.md 1, 4.2)")
public class PublicRecruitmentController {
    private final RecruitmentRoundService roundService;
    private final RecruitmentApplicationService applicationService;

    @GetMapping
    @Operation(summary = "Đợt tuyển đang mở",
            description = "accepting=false nếu chưa tới giờ mở đơn hoặc đã quá giờ đóng đơn. Không có đợt mở -> 204")
    public ResponseEntity<PublicRoundResponse> getOpenRound() {
        return roundService.getOpenRound()
                .map(ResponseEntity::ok)
                .orElseGet(() -> ResponseEntity.noContent().build());
    }

    @PostMapping("/applications")
    @Operation(summary = "Nộp đơn ứng tuyển CTV",
            description = "Không cần tài khoản. 409 nếu đợt không nhận đơn hoặc email đã nộp trong đợt; "
                    + "400 nếu ban không tuyển trong đợt. Gửi email xác nhận sau khi lưu")
    public ResponseEntity<ApplicationSubmittedResponse> submit(@Valid @RequestBody ApplicationRequest request) {
        return new ResponseEntity<>(applicationService.submit(request), HttpStatus.CREATED);
    }
}
