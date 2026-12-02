package feveid.proposal.events;

import java.util.List;

// Người đề xuất vừa gửi (hoặc gửi lại sau khi sửa): báo cho mọi BCN chưa bị loại, trừ chính người gửi
// (người gửi cũng có thể là BCN). Giống EventCancelledEvent: bên phát tính sẵn danh sách người nhận
public record ProposalSubmittedEvent(Long proposalId, String title, String proposerName, boolean resubmitted,
                                     List<Long> reviewerIds) {
}
