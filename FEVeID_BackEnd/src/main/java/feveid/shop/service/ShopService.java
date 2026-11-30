package feveid.shop.service;

import feveid.shop.dto.ShopResponse;

import java.util.List;

// Shop nhìn từ phía member (requirements.md 11.3). Đổi quà / hủy thêm ở Bài 15.3
public interface ShopService {
    List<ShopResponse> getMyShops(String email);
}
