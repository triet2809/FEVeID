import type { MemberStatus } from "../api/types";

// Record<enum, ...>: backend thêm trạng thái mới → sinh lại schema.d.ts → TS báo thiếu ở đây
export const MEMBER_STATUS_TAGS: Record<
  MemberStatus,
  { label: string; color: string }
> = {
  CTV: { label: "Cộng tác viên", color: "blue" },
  ACTIVE: { label: "Đang hoạt động", color: "green" },
  INACTIVE: { label: "Tạm nghỉ", color: "default" },
  DISQUALIFIED: { label: "Đã loại", color: "red" },
};

// Chép từ MemberStatus.canTransitionTo bên backend, chỉ để giao diện không hiện lựa chọn chắc chắn bị từ chối.
// Backend vẫn là nơi kiểm tra thật (409 nếu sai); sửa luật thì sửa CẢ HAI chỗ
export const ALLOWED_TRANSITIONS: Record<MemberStatus, MemberStatus[]> = {
  CTV: ["ACTIVE", "DISQUALIFIED"],
  INACTIVE: ["ACTIVE", "DISQUALIFIED"],
  ACTIVE: ["INACTIVE", "DISQUALIFIED"],
  DISQUALIFIED: [],
};

// "Nguyễn Văn Đạt" → "nguyen van dat": gõ không dấu vẫn tìm ra tên có dấu
export function normalizeForSearch(text: string): string {
  return text
    .normalize("NFD") // tách "ễ" thành "e" + các dấu
    .replace(/\p{Diacritic}/gu, "") // bỏ dấu
    .replace(/đ/g, "d")
    .replace(/Đ/g, "D")
    .toLowerCase();
}
