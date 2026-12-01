package feveid.member.events;

import feveid.member.enums.MemberStatus;

// Phát khi HR đổi trạng thái thành viên (đổi thành công mới phát). actorMemberId = người bấm, để listener
// không báo cho chính họ khi họ tự đổi của mình
public record MemberStatusChangedEvent(Long memberId, MemberStatus from, MemberStatus to, Long actorMemberId) {
}
