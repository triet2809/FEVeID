package feveid.shop.enums;

import java.util.Set;

// requirements.md 11.5: RESERVED -> DELIVERED, hoặc CANCELLED (hoàn điểm)
public enum RedemptionStatus {
    RESERVED,   // đã trừ điểm, chờ nhận quà ở buổi tổng kết
    DELIVERED,  // HR/BCN đã trao quà
    CANCELLED;  // đã hủy, điểm được hoàn

    // Đang chiếm 1 món: tính vào số đã đổi (còn lại) và giới hạn mỗi người
    public static final Set<RedemptionStatus> ACTIVE = Set.of(RESERVED, DELIVERED);
}
