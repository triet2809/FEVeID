package feveid.recruitment.controller;

import feveid.recruitment.dto.RoundOpenRequest;
import feveid.recruitment.dto.RoundRequest;
import feveid.recruitment.dto.RoundResponse;
import feveid.recruitment.service.RecruitmentRoundService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

// HR/BCN quản lý đợt tuyển. Trưởng/Phó ban chỉ xem (để chọn đợt khi xem đơn vào ban mình)
@RestController
@RequestMapping("/api/recruitment/rounds")
@RequiredArgsConstructor
@Tag(name = "Recruitment", description = "Tuyển cộng tác viên (requirements.md 1, 4.2)")
public class RecruitmentRoundController {
    private static final String CAN_VIEW =
            "hasAnyRole('HR', 'PRESIDENT') or @departmentAccess.isManager(authentication.name)";

    private final RecruitmentRoundService roundService;

    @GetMapping
    @PreAuthorize(CAN_VIEW)
    @Operation(summary = "Danh sách đợt tuyển", description = "Mở đơn muộn nhất trước")
    public ResponseEntity<List<RoundResponse>> getRounds() {
        return ResponseEntity.ok(roundService.getRounds());
    }

    @GetMapping("/{id}")
    @PreAuthorize(CAN_VIEW)
    @Operation(summary = "Xem một đợt tuyển")
    public ResponseEntity<RoundResponse> getRound(@PathVariable Long id) {
        return ResponseEntity.ok(roundService.getRound(id));
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('HR', 'PRESIDENT')")
    @Operation(summary = "Tạo đợt tuyển", description = "Tạo xong ở trạng thái đóng, mở bằng PATCH /{id}/open")
    public ResponseEntity<RoundResponse> createRound(@Valid @RequestBody RoundRequest request) {
        return new ResponseEntity<>(roundService.create(request), HttpStatus.CREATED);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('HR', 'PRESIDENT')")
    @Operation(summary = "Sửa đợt tuyển", description = "Sửa được cả khi đang mở")
    public ResponseEntity<RoundResponse> updateRound(@PathVariable Long id, @Valid @RequestBody RoundRequest request) {
        return ResponseEntity.ok(roundService.update(id, request));
    }

    @PatchMapping("/{id}/open")
    @PreAuthorize("hasAnyRole('HR', 'PRESIDENT')")
    @Operation(summary = "Mở/đóng đợt tuyển",
            description = "Cùng lúc chỉ một đợt mở: đang có đợt khác mở -> 409. Đợt đã quá giờ đóng đơn -> 409")
    public ResponseEntity<RoundResponse> changeOpen(@PathVariable Long id,
                                                    @Valid @RequestBody RoundOpenRequest request) {
        return ResponseEntity.ok(roundService.changeOpen(id, request));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAnyRole('HR', 'PRESIDENT')")
    @Operation(summary = "Xóa đợt tuyển", description = "Chỉ khi chưa có đơn nào")
    public ResponseEntity<Void> deleteRound(@PathVariable Long id) {
        roundService.delete(id);
        return ResponseEntity.noContent().build();
    }
}
