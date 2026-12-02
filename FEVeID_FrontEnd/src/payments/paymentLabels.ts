import type { PaymentOutcome, PaymentResolution, PaymentTransactionFilter } from "../api/types";

// Record<enum>: backend thêm giá trị → sinh lại schema.d.ts → TS báo thiếu ở đây

// Kết quả tự động của webhook (Bài 18.2). hint = HR nên làm gì với loại này
export const PAYMENT_OUTCOME_TAGS: Record<PaymentOutcome, { label: string; color: string; hint: string }> = {
  MATCHED: { label: "Khớp", color: "green", hint: "Đúng mã, đúng số tiền: vé đã tự xác nhận." },
  OVERPAID: {
    label: "Chuyển thừa",
    color: "orange",
    hint: "Vé đã tự xác nhận. Hoàn phần thừa cho người chuyển rồi chọn \"Đã hoàn tiền\".",
  },
  UNDERPAID: {
    label: "Chuyển thiếu",
    color: "red",
    hint:
      "Vé vẫn chờ thanh toán. Người đó chuyển nốt phần còn lại thì xác nhận đăng ký (gộp hai lần chuyển), " +
      "không thì hoàn tiền.",
  },
  NOT_PENDING: {
    label: "Đăng ký không còn chờ",
    color: "volcano",
    hint:
      "Tiền về khi đăng ký đã hết hạn giữ chỗ / đã hủy / đã trả rồi. Hoàn tiền, hoặc nhờ người đó đăng ký lại " +
      "rồi xác nhận bằng mã thanh toán MỚI.",
  },
  NO_CODE: {
    label: "Không có mã",
    color: "purple",
    hint: "Nội dung chuyển khoản không có mã FEV... Hỏi người chuyển mã đăng ký của họ, hoặc hoàn tiền.",
  },
  UNKNOWN_CODE: {
    label: "Mã không tồn tại",
    color: "magenta",
    hint: "Mã đúng dạng nhưng không khớp đăng ký nào (có thể gõ nhầm). Tìm đúng mã rồi xác nhận, hoặc hoàn tiền.",
  },
};

export const PAYMENT_RESOLUTION_LABELS: Record<PaymentResolution, string> = {
  CONFIRMED_REGISTRATION: "Xác nhận đăng ký",
  REFUNDED: "Đã hoàn tiền",
  NO_ACTION: "Không cần xử lý",
};

export const PAYMENT_FILTER_LABELS: Record<PaymentTransactionFilter, string> = {
  NEEDS_REVIEW: "Cần xử lý",
  RESOLVED: "Đã xử lý",
  ALL: "Tất cả giao dịch",
};
