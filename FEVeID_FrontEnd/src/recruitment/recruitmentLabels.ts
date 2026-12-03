import type { ApplicationStatus, RoundResponse } from "../api/types";

// Record<enum>: backend thêm giá trị → sinh lại schema.d.ts → TS báo thiếu ở đây.
// Thứ tự khai báo = thứ tự các vòng (dùng cho ô chọn trạng thái)
export const APPLICATION_STATUS_TAGS: Record<ApplicationStatus, { label: string; color: string }> = {
  APPLIED: { label: "Đã nộp", color: "blue" },
  SCREENING: { label: "Sàng lọc", color: "geekblue" },
  INTERVIEW: { label: "Phỏng vấn", color: "purple" },
  PASSED: { label: "Đạt", color: "green" },
  REJECTED: { label: "Không đạt", color: "red" },
};

export const APPLICATION_STATUSES = Object.keys(APPLICATION_STATUS_TAGS) as ApplicationStatus[];

// Giống ApplicationStatus.canMoveTo bên backend: chỉ đi tới (được bỏ qua vòng), Không đạt bất cứ lúc nào
// trước khi có kết quả; Đạt / Không đạt thì khóa. Giữ nguyên trạng thái luôn được (chỉ sửa ghi chú)
export function allowedNextStatuses(current: ApplicationStatus): ApplicationStatus[] {
  if (current === "PASSED" || current === "REJECTED") {
    return [current];
  }
  const index = APPLICATION_STATUSES.indexOf(current);
  return APPLICATION_STATUSES.filter((s, i) => i >= index || s === "REJECTED");
}

// Trạng thái hiển thị của một đợt: HR mở/đóng tay + khung giờ nhận đơn
export function roundState(round: Pick<RoundResponse, "open" | "accepting" | "opensAt">): {
  label: string;
  color: string;
} {
  if (!round.open) return { label: "Đóng", color: "default" };
  if (round.accepting) return { label: "Đang nhận đơn", color: "green" };
  return new Date(round.opensAt) > new Date()
    ? { label: "Mở, chưa tới giờ nhận đơn", color: "gold" }
    : { label: "Mở, đã hết hạn nhận đơn", color: "orange" };
}
