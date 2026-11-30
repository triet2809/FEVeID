package feveid.journey.enums;

// Loại mốc trên timeline Personal Journey (requirements.md 2.3).
// THỨ TỰ KHAI BÁO CÓ Ý NGHĨA: hai mốc cùng ngày thì xếp theo thứ tự này (Enum so sánh theo thứ tự khai báo).
// Vd chuyển ban trong một ngày: "rời ban A" (DEPARTMENT_LEFT) phải đứng trước "vào ban B" (DEPARTMENT_JOINED)
public enum TimelineKind {
    JOINED,             // gia nhập CLB (members.joined_at)
    STATUS_CHANGED,     // đổi trạng thái: CTV -> chính thức...
    ROLE_CHANGED,       // đổi vai trò CLB: thành viên -> HR / Ban Chủ nhiệm
    DEPARTMENT_LEFT,    // rời một ban (hoặc thôi một chức vụ trong ban)
    DEPARTMENT_JOINED,  // vào một ban với một chức vụ
    EVENT               // tổ chức / hỗ trợ / tham gia một sự kiện đã chốt
}
