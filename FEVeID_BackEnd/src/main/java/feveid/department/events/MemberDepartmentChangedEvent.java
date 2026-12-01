package feveid.department.events;

import feveid.department.enums.DepartmentPosition;

// Phát khi HR gán / chuyển ban / đổi chức vụ / rút khỏi ban. Giá trị "trước" null = chưa ở ban nào;
// giá trị "sau" null = vừa bị rút khỏi ban. Dùng tên ban (không phải entity) cho listener ghép câu
public record MemberDepartmentChangedEvent(
        Long memberId,
        String previousDepartmentName,
        DepartmentPosition previousPosition,
        String departmentName,
        DepartmentPosition position,
        Long actorMemberId) {

    public boolean removed() {
        return departmentName == null;
    }
}
