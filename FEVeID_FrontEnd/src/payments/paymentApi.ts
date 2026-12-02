import { api } from "../api/client";
import type {
  PaymentTransactionFilter,
  PaymentTransactionPageResponse,
  PaymentTransactionResponse,
  ResolvePaymentRequest,
} from "../api/types";

// Mỗi hàm = một endpoint của PaymentReconciliationController (HR, BCN)

// page bắt đầu từ 0 (kiểu Spring), khác antd Pagination bắt đầu từ 1 → đổi ở trang, không đổi ở đây
export function fetchPaymentTransactions(
  filter: PaymentTransactionFilter,
  page: number,
  size: number,
): Promise<PaymentTransactionPageResponse> {
  return api.get<PaymentTransactionPageResponse>(
    `/api/payments/transactions?filter=${filter}&page=${page}&size=${size}`,
  );
}

export function resolvePaymentTransaction(
  id: number,
  request: ResolvePaymentRequest,
): Promise<PaymentTransactionResponse> {
  return api.post<PaymentTransactionResponse>(`/api/payments/transactions/${id}/resolve`, request);
}
