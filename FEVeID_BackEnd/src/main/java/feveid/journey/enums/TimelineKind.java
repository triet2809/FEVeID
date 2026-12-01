package feveid.journey.enums;

// Loại mốc trên timeline Personal Journey (requirements.md 2.3).
// sameDayRank: hai mốc CÙNG NGÀY xếp theo hạng này (nhỏ trước). Vào ban / rời ban dùng CHUNG một hạng:
// thứ tự giữa chúng lấy theo thứ tự thời gian thật của các lần ở ban (JourneyTimeline xếp sẵn rồi nhờ sort ổn định
// giữ nguyên). Nếu tách hạng (rời luôn trước vào) thì "vào rồi rời cùng một ban trong một ngày" bị hiện ngược
public enum TimelineKind {
    JOINED(0),             // gia nhập CLB (members.joined_at)
    STATUS_CHANGED(1),     // đổi trạng thái: CTV -> chính thức...
    ROLE_CHANGED(2),       // đổi vai trò CLB: thành viên -> HR / Ban Chủ nhiệm
    DEPARTMENT_LEFT(3),    // rời một ban (hoặc thôi một chức vụ trong ban)
    DEPARTMENT_JOINED(3),  // vào một ban với một chức vụ
    EVENT(4);              // tổ chức / hỗ trợ / tham gia một sự kiện đã chốt

    private final int sameDayRank;

    TimelineKind(int sameDayRank) {
        this.sameDayRank = sameDayRank;
    }

    public int sameDayRank() {
        return sameDayRank;
    }
}
