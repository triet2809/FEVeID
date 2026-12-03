package feveid.recruitment.enums;

// APPLIED -> SCREENING -> INTERVIEW -> PASSED, hoặc REJECTED ở bất kỳ bước nào trước khi có kết quả.
// Thứ tự khai báo = thứ tự các vòng (enum so sánh theo ordinal)
public enum ApplicationStatus {
    APPLIED,
    SCREENING,
    INTERVIEW,
    PASSED,
    REJECTED;

    public boolean isFinal() {
        return this == PASSED || this == REJECTED;
    }

    // Chỉ đi tới (được bỏ qua vòng, vd APPLIED -> INTERVIEW), không lùi; đã có kết quả thì khóa
    public boolean canMoveTo(ApplicationStatus target) {
        if (isFinal()) {
            return false;
        }
        return target == REJECTED || target.ordinal() > ordinal();
    }
}
