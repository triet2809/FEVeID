import { keepPreviousData, useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { App } from "antd";
import { errorMessage } from "../api/client";
import type { PaymentTransactionFilter, ResolvePaymentRequest } from "../api/types";
import { eventRegistrationsKey } from "../registrations/registrationQueries";
import { fetchPaymentTransactions, resolvePaymentTransaction } from "./paymentApi";

// ["payments", "transactions", filter, page, size]. Xử lý một giao dịch làm đổi cả 3 bộ lọc → invalidate cả cụm
export const PAYMENTS_KEY = ["payments"] as const;

// Giao dịch do SePay báo về bất cứ lúc nào (không phải do người đang xem tạo ra) → staleTime 0: mỗi lần mở
// trang / quay lại tab là hỏi lại. placeholderData: đổi trang thì giữ bảng cũ tới khi trang mới về
export function usePaymentTransactions(filter: PaymentTransactionFilter, page: number, size: number) {
  return useQuery({
    queryKey: [...PAYMENTS_KEY, "transactions", filter, page, size],
    queryFn: () => fetchPaymentTransactions(filter, page, size),
    staleTime: 0,
    placeholderData: keepPreviousData,
  });
}

export function useResolvePayment(onDone: () => void) {
  const queryClient = useQueryClient();
  const { message } = App.useApp();
  return useMutation({
    mutationFn: (vars: { id: number; request: ResolvePaymentRequest }) =>
      resolvePaymentTransaction(vars.id, vars.request),
    onSuccess: (saved) => {
      queryClient.invalidateQueries({ queryKey: PAYMENTS_KEY });
      // Xác nhận tay làm đổi trạng thái một đăng ký → danh sách đăng ký của sự kiện đó cũng cũ
      if (saved.resolvedRegistration) {
        queryClient.invalidateQueries({ queryKey: eventRegistrationsKey(saved.resolvedRegistration.eventId) });
      }
      message.success(
        saved.resolution === "CONFIRMED_REGISTRATION"
          ? `Đã xác nhận đăng ký của ${saved.resolvedRegistration?.fullName}, email xác nhận sẽ được gửi`
          : "Đã ghi lại cách xử lý",
      );
      onDone();
    },
    // vd 409 "đăng ký không còn chờ thanh toán", 409 "đã được xử lý" (người khác vừa xử lý xong)
    onError: (err) => {
      queryClient.invalidateQueries({ queryKey: PAYMENTS_KEY });
      message.error(errorMessage(err));
    },
  });
}
