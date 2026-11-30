package feveid.shop.dto;

import jakarta.validation.constraints.NotNull;

// Boolean (không phải boolean): thiếu field thì @NotNull báo 400 thay vì lặng lẽ thành false
public record RewardVisibilityRequest(@NotNull Boolean hidden) {
}
