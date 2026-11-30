package feveid.shop.controller;

import feveid.shop.dto.RewardRequest;
import feveid.shop.dto.RewardResponse;
import feveid.shop.dto.RewardVisibilityRequest;
import feveid.shop.service.RewardService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.List;

// Quản lý phần quà cho HR/BCN. Member xem gian hàng qua ShopController
@RestController
@RequiredArgsConstructor
@PreAuthorize("hasAnyRole('HR', 'PRESIDENT')")
@Tag(name = "Reward", description = "Quản lý phần quà trong gian hàng đổi quà của từng kỳ (requirements.md 11.4)")
public class RewardController {
    private final RewardService rewardService;

    @GetMapping("/api/terms/{termId}/rewards")
    @Operation(summary = "Danh sách quà của một kỳ", description = "Gồm cả món ẩn, kèm số đã đổi và số còn lại")
    public ResponseEntity<List<RewardResponse>> getRewards(@PathVariable Long termId) {
        return ResponseEntity.ok(rewardService.getRewards(termId));
    }

    @PostMapping("/api/terms/{termId}/rewards")
    @Operation(summary = "Thêm phần quà vào gian hàng của kỳ", description = "409 nếu trùng tên trong cùng kỳ")
    public ResponseEntity<RewardResponse> createReward(@PathVariable Long termId,
                                                       @Valid @RequestBody RewardRequest request) {
        return new ResponseEntity<>(rewardService.createReward(termId, request), HttpStatus.CREATED);
    }

    @PutMapping("/api/rewards/{id}")
    @Operation(summary = "Sửa phần quà",
            description = "409 nếu số lượng nhỏ hơn số đã có người đổi. Đổi giá chỉ áp dụng cho lượt đổi sau")
    public ResponseEntity<RewardResponse> updateReward(@PathVariable Long id,
                                                       @Valid @RequestBody RewardRequest request) {
        return ResponseEntity.ok(rewardService.updateReward(id, request));
    }

    @PatchMapping("/api/rewards/{id}/visibility")
    @Operation(summary = "Ẩn/hiện phần quà", description = "Món ẩn: member không thấy, không đổi được; lượt đã đổi giữ nguyên")
    public ResponseEntity<RewardResponse> changeVisibility(@PathVariable Long id,
                                                           @Valid @RequestBody RewardVisibilityRequest request) {
        return ResponseEntity.ok(rewardService.changeVisibility(id, request.hidden()));
    }

    @PutMapping(value = "/api/rewards/{id}/image", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @Operation(summary = "Tải ảnh phần quà", description = "JPG, PNG hoặc WebP, tối đa 10MB. Tải lại thì thay ảnh cũ")
    public ResponseEntity<RewardResponse> uploadImage(@PathVariable Long id,
                                                      @RequestParam("file") MultipartFile file) throws IOException {
        return ResponseEntity.ok(rewardService.uploadImage(id, file.getBytes()));
    }

    @DeleteMapping("/api/rewards/{id}/image")
    @Operation(summary = "Xóa ảnh phần quà")
    public ResponseEntity<RewardResponse> deleteImage(@PathVariable Long id) {
        return ResponseEntity.ok(rewardService.deleteImage(id));
    }
}
