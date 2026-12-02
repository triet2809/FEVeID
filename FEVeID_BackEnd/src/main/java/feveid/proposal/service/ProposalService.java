package feveid.proposal.service;

import feveid.proposal.dto.ProposalDecisionRequest;
import feveid.proposal.dto.ProposalRequest;
import feveid.proposal.dto.ProposalResponse;
import feveid.proposal.dto.ProposalSummaryResponse;
import feveid.proposal.enums.ProposalFilter;

import java.util.List;

// Event Proposal (requirements.md 2.5, 5.3). email = authentication.getName()
public interface ProposalService {

    // ---------- Người đề xuất (mọi thành viên) ----------

    List<ProposalSummaryResponse> getMyProposals(String email);

    // Tạo ở DRAFT
    ProposalResponse create(String email, ProposalRequest request);

    // Người đề xuất xem được mọi đề xuất của mình; BCN xem được mọi đề xuất đã gửi (không xem bản nháp người khác).
    // Còn lại 404 (không để lộ là đề xuất có tồn tại)
    ProposalResponse get(String email, Long id);

    // Chỉ khi DRAFT / REVISION_REQUIRED, chỉ người đề xuất
    ProposalResponse update(String email, Long id, ProposalRequest request);

    // DRAFT / REVISION_REQUIRED -> SUBMITTED. Phải đủ mục tiêu, kế hoạch, thời gian, địa điểm
    ProposalResponse submit(String email, Long id);

    // Chỉ xóa được bản nháp chưa gửi lần nào
    void delete(String email, Long id);

    // ---------- BCN ----------

    List<ProposalSummaryResponse> getProposals(ProposalFilter filter);

    // SUBMITTED -> UNDER_REVIEW, ghi người nhận duyệt
    ProposalResponse claim(String email, Long id);

    // UNDER_REVIEW -> APPROVED / REJECTED / REVISION_REQUIRED, ghi lịch sử góp ý.
    // APPROVED: tạo sự kiện DRAFT điền sẵn từ đề xuất, người đề xuất làm người phụ trách + ORGANIZER trong team
    ProposalResponse decide(String email, Long id, ProposalDecisionRequest request);
}
