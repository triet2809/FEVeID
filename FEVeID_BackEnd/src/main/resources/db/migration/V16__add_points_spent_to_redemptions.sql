-- Số điểm đã trừ của lượt đổi, chụp lại lúc đổi (Bài 15.3). HR đổi giá quà sau đó (rewards.point_cost)
-- thì lúc hủy vẫn hoàn ĐÚNG số đã trừ chứ không phải giá mới.
-- NOT NULL không cần DEFAULT: chưa có API nào tạo lượt đổi trước V16 nên bảng còn trống
ALTER TABLE redemptions ADD COLUMN points_spent INTEGER NOT NULL;
ALTER TABLE redemptions ADD CONSTRAINT chk_redemptions_points_spent CHECK (points_spent > 0);
