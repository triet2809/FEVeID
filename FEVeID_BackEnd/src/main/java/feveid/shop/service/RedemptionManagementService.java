package feveid.shop.service;

import feveid.shop.dto.RedemptionResponse;
import feveid.shop.enums.RedemptionStatus;

import java.util.List;

// Đăng ký nhận quà nhìn từ phía HR/BCN (requirements.md 11.4): danh sách, trao quà, xuất CSV.
// HR/BCN hủy giúp dùng chung ShopService.cancel
public interface RedemptionManagementService {
    // status null = mọi trạng thái
    List<RedemptionResponse> getTermRedemptions(Long termId, RedemptionStatus status);

    RedemptionResponse deliver(String staffEmail, Long redemptionId);

    // File CSV (UTF-8 có BOM để Excel đọc đúng tiếng Việt) các lượt RESERVED + DELIVERED của kỳ
    CsvExport exportTermRedemptions(Long termId);

    record CsvExport(String fileName, byte[] content) {
    }
}
