package feveid.shop.service;

import feveid.shop.dto.RedemptionResponse;
import feveid.shop.dto.ShopResponse;

import java.util.List;

// Shop nhìn từ phía member (requirements.md 11.3)
public interface ShopService {
    List<ShopResponse> getMyShops(String email);

    // Đổi 1 món: trừ điểm của kỳ chứa món quà, giữ 1 món (RESERVED)
    RedemptionResponse redeem(String email, Long rewardId);

    // Hủy lượt đổi RESERVED, hoàn đúng số điểm đã trừ. Member: chỉ lượt của mình, khi gian hàng còn mở.
    // HR/BCN: lượt của bất kỳ ai, bất cứ lúc nào
    RedemptionResponse cancel(String email, Long redemptionId);

    List<RedemptionResponse> getMyRedemptions(String email);
}
