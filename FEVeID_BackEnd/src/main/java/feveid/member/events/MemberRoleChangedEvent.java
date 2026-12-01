package feveid.member.events;

import feveid.account.enums.AccountRole;

// Phát khi HR đổi vai trò toàn CLB và vai trò thật sự thay đổi (gửi lại đúng vai trò cũ thì không phát).
// Không cần actor: tự đổi vai trò của chính mình đã bị chặn (409)
public record MemberRoleChangedEvent(Long memberId, AccountRole from, AccountRole to) {
}
