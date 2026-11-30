import type { RedemptionStatus } from "../api/types";

// Record<enum>: backend thêm trạng thái → sinh lại schema.d.ts → TS báo thiếu ở đây
export const REDEMPTION_STATUS_TAGS: Record<
  RedemptionStatus,
  { label: string; color: string }
> = {
  RESERVED: { label: "Chờ nhận", color: "gold" },
  DELIVERED: { label: "Đã trao", color: "green" },
  CANCELLED: { label: "Đã hủy", color: "default" },
};

// Ảnh Cloudinary thu nhỏ (giống bannerThumb của sự kiện). c_limit: chỉ thu nhỏ, không cắt;
// khung hiển thị tự cắt bằng object-fit: cover
export function rewardThumb(url: string, width: number): string {
  return url.replace("/upload/", `/upload/w_${width},c_limit,f_auto,q_auto/`);
}
