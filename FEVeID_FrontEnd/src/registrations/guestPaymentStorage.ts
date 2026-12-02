import type { PaymentInstructions } from "../api/types";

// Khách không có "sự kiện của tôi": lỡ tải lại / đóng trang lúc đang chờ chuyển khoản là mất mã QR, mà email đó
// lại đang giữ chỗ (đăng ký lại bị 409) tới khi hết 15 phút. → Lưu tạm mã vào localStorage của trình duyệt theo
// từng sự kiện, mở lại trang là hiện lại màn hình QR. Chỉ là tiện ích: không đọc được (chế độ ẩn danh, chặn
// lưu trữ) thì coi như không có, trang vẫn chạy
export type StoredGuestPayment = {
  email: string;
  payment: PaymentInstructions;
};

const keyOf = (eventId: number) => `feveid.guest-payment.${eventId}`;

export function loadGuestPayment(eventId: number): StoredGuestPayment | null {
  try {
    const raw = localStorage.getItem(keyOf(eventId));
    return raw ? (JSON.parse(raw) as StoredGuestPayment) : null;
  } catch {
    return null;
  }
}

export function saveGuestPayment(eventId: number, value: StoredGuestPayment) {
  try {
    localStorage.setItem(keyOf(eventId), JSON.stringify(value));
  } catch {
    // bỏ qua: không lưu được thì chỉ mất tiện ích "mở lại trang"
  }
}

export function clearGuestPayment(eventId: number) {
  try {
    localStorage.removeItem(keyOf(eventId));
  } catch {
    // bỏ qua
  }
}
