package feveid.member.service;

import feveid.account.enums.AccountRole;
import feveid.member.entity.Member;
import feveid.member.entity.MemberChange;
import feveid.member.enums.MemberChangeType;
import feveid.member.enums.MemberStatus;
import feveid.member.repository.MemberChangeRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

// Ghi lịch sử vai trò / trạng thái cho Personal Journey (Bài 16.1). Gọi NGAY CẠNH chỗ set giá trị mới,
// trong cùng @Transactional của người gọi: đổi thất bại (409, rollback) thì dòng lịch sử cũng không được ghi.
// actor = HR thực hiện; null = hệ thống (tài khoản HR đầu tiên, dữ liệu dev)
@Component
@RequiredArgsConstructor
public class MemberHistory {

    private final MemberChangeRepository memberChangeRepository;

    // Tài khoản mới: giá trị ban đầu của cả vai trò lẫn trạng thái (from = null)
    public void recordCreated(Member member, AccountRole role, MemberStatus status, Member actor) {
        save(member, MemberChangeType.ROLE, null, role.name(), actor);
        save(member, MemberChangeType.STATUS, null, status.name(), actor);
    }

    public void recordRole(Member member, AccountRole from, AccountRole to, Member actor) {
        save(member, MemberChangeType.ROLE, from.name(), to.name(), actor);
    }

    public void recordStatus(Member member, MemberStatus from, MemberStatus to, Member actor) {
        save(member, MemberChangeType.STATUS, from.name(), to.name(), actor);
    }

    private void save(Member member, MemberChangeType type, String from, String to, Member actor) {
        memberChangeRepository.save(MemberChange.builder()
                .member(member)
                .type(type)
                .fromValue(from)
                .toValue(to)
                .changedBy(actor)
                .build());
    }
}
