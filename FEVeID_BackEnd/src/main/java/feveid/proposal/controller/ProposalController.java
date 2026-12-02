package feveid.proposal.controller;

import feveid.proposal.dto.ProposalDecisionRequest;
import feveid.proposal.dto.ProposalRequest;
import feveid.proposal.dto.ProposalResponse;
import feveid.proposal.dto.ProposalSummaryResponse;
import feveid.proposal.enums.ProposalFilter;
import feveid.proposal.service.ProposalService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

// Mọi thành viên đã đăng nhập: đề xuất của mình. Các API duyệt: chỉ BCN (chốt 03/12, HR không xem đề xuất)
@RestController
@RequestMapping("/api/proposals")
@RequiredArgsConstructor
@Tag(name = "Event Proposal", description = "Đề xuất tổ chức sự kiện và duyệt đề xuất (requirements.md 2.5, 5.3)")
public class ProposalController {
    private final ProposalService proposalService;

    @GetMapping("/mine")
    @Operation(summary = "Đề xuất của tôi", description = "Mới sửa trước, gồm cả bản nháp")
    public ResponseEntity<List<ProposalSummaryResponse>> getMyProposals(Authentication authentication) {
        return ResponseEntity.ok(proposalService.getMyProposals(authentication.getName()));
    }

    @PostMapping
    @Operation(summary = "Tạo đề xuất", description = "Lưu ở trạng thái DRAFT; chỉ bắt buộc tên")
    public ResponseEntity<ProposalResponse> createProposal(Authentication authentication,
                                                   @Valid @RequestBody ProposalRequest request) {
        return new ResponseEntity<>(proposalService.create(authentication.getName(), request), HttpStatus.CREATED);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Xem một đề xuất",
            description = "Người đề xuất, hoặc BCN (khi đề xuất đã gửi). Kèm lịch sử góp ý của BCN")
    public ResponseEntity<ProposalResponse> getProposal(Authentication authentication, @PathVariable Long id) {
        return ResponseEntity.ok(proposalService.get(authentication.getName(), id));
    }

    @PutMapping("/{id}")
    @Operation(summary = "Sửa đề xuất", description = "Chỉ người đề xuất, khi DRAFT hoặc REVISION_REQUIRED")
    public ResponseEntity<ProposalResponse> updateProposal(Authentication authentication, @PathVariable Long id,
                                                   @Valid @RequestBody ProposalRequest request) {
        return ResponseEntity.ok(proposalService.update(authentication.getName(), id, request));
    }

    @PostMapping("/{id}/submit")
    @Operation(summary = "Gửi đề xuất cho BCN",
            description = "DRAFT / REVISION_REQUIRED -> SUBMITTED. Cần đủ mục tiêu, kế hoạch, thời gian, địa điểm")
    public ResponseEntity<ProposalResponse> submitProposal(Authentication authentication, @PathVariable Long id) {
        return ResponseEntity.ok(proposalService.submit(authentication.getName(), id));
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Xóa bản nháp", description = "Chỉ bản nháp chưa gửi lần nào")
    public ResponseEntity<Void> deleteProposal(Authentication authentication, @PathVariable Long id) {
        proposalService.delete(authentication.getName(), id);
        return ResponseEntity.noContent().build();
    }

    // ---------- BCN ----------

    @GetMapping
    @PreAuthorize("hasRole('PRESIDENT')")
    @Operation(summary = "Danh sách đề xuất để duyệt",
            description = "filter: PENDING (mặc định: SUBMITTED + UNDER_REVIEW), REVISION_REQUIRED, DECIDED "
                    + "(APPROVED + REJECTED), ALL. Không bao giờ có bản nháp. Mới gửi trước")
    public ResponseEntity<List<ProposalSummaryResponse>> getProposals(
            @RequestParam(defaultValue = "PENDING") ProposalFilter filter) {
        return ResponseEntity.ok(proposalService.getProposals(filter));
    }

    @PostMapping("/{id}/claim")
    @PreAuthorize("hasRole('PRESIDENT')")
    @Operation(summary = "Nhận duyệt", description = "SUBMITTED -> UNDER_REVIEW")
    public ResponseEntity<ProposalResponse> claimProposal(Authentication authentication, @PathVariable Long id) {
        return ResponseEntity.ok(proposalService.claim(authentication.getName(), id));
    }

    @PostMapping("/{id}/decision")
    @PreAuthorize("hasRole('PRESIDENT')")
    @Operation(summary = "Ra quyết định",
            description = "Chỉ khi UNDER_REVIEW. REJECTED / REVISION_REQUIRED bắt buộc có nhận xét. "
                    + "APPROVED tạo sự kiện DRAFT điền sẵn, người đề xuất phụ trách")
    public ResponseEntity<ProposalResponse> decideProposal(Authentication authentication, @PathVariable Long id,
                                                   @Valid @RequestBody ProposalDecisionRequest request) {
        return ResponseEntity.ok(proposalService.decide(authentication.getName(), id, request));
    }
}
