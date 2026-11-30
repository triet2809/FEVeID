package feveid.shop.controller;

import feveid.shop.dto.RedemptionResponse;
import feveid.shop.dto.ShopResponse;
import feveid.shop.service.ShopService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

// Shop đổi quà cho mọi thành viên đã đăng nhập (SecurityConfig: anyRequest().authenticated())
@RestController
@RequiredArgsConstructor
@Tag(name = "Shop", description = "Gian hàng đổi quà cho thành viên (requirements.md 11.3)")
public class ShopController {
    private final ShopService shopService;

    @GetMapping("/api/shop")
    @Operation(summary = "Các gian hàng đang mở",
            description = "Mỗi gian hàng: số dư điểm của tôi trong kỳ đó + các món không ẩn (còn lại, tôi đã đổi mấy lượt). "
                    + "Không có gian nào mở -> danh sách rỗng")
    public ResponseEntity<List<ShopResponse>> getMyShops(Authentication authentication) {
        return ResponseEntity.ok(shopService.getMyShops(authentication.getName()));
    }

    @PostMapping("/api/rewards/{rewardId}/redemptions")
    @Operation(summary = "Đổi 1 món quà",
            description = "Trừ điểm của kỳ chứa món quà. 404 món không tồn tại/đang ẩn; "
                    + "409 gian hàng đóng, hết quà, đã đổi tối đa, không đủ điểm")
    public ResponseEntity<RedemptionResponse> redeem(Authentication authentication, @PathVariable Long rewardId) {
        return new ResponseEntity<>(shopService.redeem(authentication.getName(), rewardId), HttpStatus.CREATED);
    }

    @PostMapping("/api/redemptions/{id}/cancel")
    @Operation(summary = "Hủy lượt đổi quà (hoàn điểm)",
            description = "Member: lượt của mình, khi gian hàng còn mở. HR/BCN: lượt của bất kỳ ai, bất cứ lúc nào. "
                    + "409 nếu đã trao hoặc đã hủy")
    public ResponseEntity<RedemptionResponse> cancel(Authentication authentication, @PathVariable Long id) {
        return ResponseEntity.ok(shopService.cancel(authentication.getName(), id));
    }

    @GetMapping("/api/redemptions/me")
    @Operation(summary = "Quà tôi đã đổi", description = "Mọi kỳ, mới nhất trước, gồm cả lượt đã hủy")
    public ResponseEntity<List<RedemptionResponse>> getMyRedemptions(Authentication authentication) {
        return ResponseEntity.ok(shopService.getMyRedemptions(authentication.getName()));
    }
}
