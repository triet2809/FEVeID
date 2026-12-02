package feveid.proposal.enums;

// requirements.md 5.3: DRAFT -> SUBMITTED -> UNDER_REVIEW -> APPROVED / REJECTED, hoặc REVISION_REQUIRED
public enum ProposalStatus {
    DRAFT,             // người đề xuất đang soạn, BCN không thấy
    SUBMITTED,         // đã gửi, chờ BCN nhận duyệt
    UNDER_REVIEW,      // một BCN đã bấm "Nhận duyệt"
    APPROVED,          // đã duyệt, có sự kiện DRAFT đi kèm
    REJECTED,          // từ chối, kết thúc
    REVISION_REQUIRED; // BCN yêu cầu sửa: người đề xuất sửa rồi gửi lại

    // Người đề xuất chỉ sửa được khi đề xuất đang nằm trong tay mình
    public boolean isEditableByProposer() {
        return this == DRAFT || this == REVISION_REQUIRED;
    }
}
