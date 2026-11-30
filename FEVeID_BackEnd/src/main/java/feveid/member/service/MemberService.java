package feveid.member.service;

import feveid.member.dto.ChangeMemberRoleRequest;
import feveid.member.dto.ChangeMemberStatusRequest;
import feveid.member.dto.MemberResponse;
import feveid.member.dto.UpdateMyProfileRequest;
import feveid.member.enums.MemberStatus;

import java.util.List;

public interface MemberService {
    MemberResponse getMyProfile(String email);
    
    MemberResponse updateMyProfile(String email, UpdateMyProfileRequest request);

    List<MemberResponse> getMembers(MemberStatus status);

    MemberResponse getMemberById(Long id);

    // actorEmail = HR đang thao tác (lấy từ JWT), ghi vào lịch sử Personal Journey
    MemberResponse changeStatus(Long id, ChangeMemberStatusRequest request, String actorEmail);

    // actorEmail = HR đang thao tác (lấy từ JWT), để chặn tự đổi vai trò của chính mình + ghi lịch sử
    MemberResponse changeRole(Long id, ChangeMemberRoleRequest request, String actorEmail);
}
