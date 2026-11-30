package feveid.shop.controller;

import feveid.shop.dto.ShopResponse;
import feveid.shop.service.ShopService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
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
}
