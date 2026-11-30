package feveid.journey.controller;

import feveid.journey.dto.JourneyResponse;
import feveid.journey.service.JourneyService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
@Tag(name = "Journey", description = "Personal Journey: hành trình của thành viên trong CLB (requirements.md 2.3)")
public class JourneyController {
    private final JourneyService journeyService;

    @GetMapping("/api/journey/me")
    @Operation(summary = "Hành trình của tôi",
            description = "Ngày gia nhập, lịch sử ban, vai trò/trạng thái, sự kiện đã tham gia (đã chốt) và timeline gộp")
    public ResponseEntity<JourneyResponse> getMyJourney(Authentication authentication) {
        return ResponseEntity.ok(journeyService.getMyJourney(authentication.getName()));
    }

    @GetMapping("/api/members/{memberId}/journey")
    @PreAuthorize("hasAnyRole('HR', 'PRESIDENT')")
    @Operation(summary = "Hành trình của một thành viên")
    public ResponseEntity<JourneyResponse> getMemberJourney(@PathVariable Long memberId) {
        return ResponseEntity.ok(journeyService.getMemberJourney(memberId));
    }
}
