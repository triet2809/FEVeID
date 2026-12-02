import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { App } from "antd";
import { errorMessage, HttpError } from "../api/client";
import type {
  CheckInCodeResponse,
  MyRegistrationResponse,
  RegistrationResponse,
} from "../api/types";
import { useMe } from "../auth/useMe";
import {
  cancelRegistration,
  checkInManually,
  fetchCheckInCode,
  fetchEventRegistrations,
  fetchGuestPaymentStatus,
  fetchMyRegistrations,
  fetchPublicEvent,
  fetchPublicEvents,
  type PublicEventFilter,
} from "./registrationApi";

// Khóa cache. Trang công khai trả nội dung KHÁC NHAU cho khách và member (member thấy cả sự kiện nội bộ),
// nên đưa signedIn vào khóa: đăng nhập xong quay lại trang thì không dùng nhầm bản đã tải lúc còn là khách
export const PUBLIC_EVENTS_KEY = ["public-events"] as const;
export const MY_REGISTRATIONS_KEY = ["my-registrations"] as const;
export const eventRegistrationsKey = (eventId: number) =>
  ["event-registrations", eventId] as const;
export const checkInCodeKey = (eventId: number) =>
  ["check-in-code", eventId] as const;

// Khách: /me trả 401 → isError → signedIn = false. Đang chờ /me thì chưa biết → tạm chưa gọi API (enabled)
function useSignedIn() {
  const me = useMe();
  return { signedIn: me.isSuccess, known: !me.isPending };
}

export function usePublicEvents(filter: PublicEventFilter) {
  const { signedIn, known } = useSignedIn();
  return useQuery({
    queryKey: [...PUBLIC_EVENTS_KEY, "list", signedIn, filter],
    queryFn: () => fetchPublicEvents(filter),
    enabled: known,
  });
}

export function usePublicEvent(id: number) {
  const { signedIn, known } = useSignedIn();
  return useQuery({
    queryKey: [...PUBLIC_EVENTS_KEY, id, signedIn],
    queryFn: () => fetchPublicEvent(id),
    enabled: known,
  });
}

export const guestPaymentStatusKey = (eventId: number, paymentCode: string) =>
  ["guest-payment-status", eventId, paymentCode] as const;

// Đang chờ thanh toán thì hỏi lại "đã nhận tiền chưa" mỗi 5 giây (Bài 18.5). Tiền về qua webhook ở backend,
// trình duyệt không được ai báo → phải tự hỏi (polling). Tab bị ẩn (điện thoại chuyển sang app ngân hàng) thì
// TanStack Query tạm ngừng hỏi, quay lại tab là hỏi ngay (refetchOnWindowFocus mặc định bật)
const PAYMENT_POLL_MS = 5_000;

// enabled: false với khách (không có "sự kiện của tôi", gọi sẽ bị 401).
// Chỉ hỏi định kỳ khi có ít nhất một đăng ký PENDING_PAYMENT; thanh toán xong (hoặc hết hạn) là tự dừng
export function useMyRegistrations(enabled = true) {
  return useQuery({
    queryKey: MY_REGISTRATIONS_KEY,
    queryFn: fetchMyRegistrations,
    enabled,
    refetchInterval: (query) =>
      hasPendingPayment(query.state.data) ? PAYMENT_POLL_MS : false,
  });
}

function hasPendingPayment(data: MyRegistrationResponse[] | undefined) {
  return data?.some((r) => r.status === "PENDING_PAYMENT") ?? false;
}

// Khách: hỏi theo mã thanh toán (API công khai, chỉ trả trạng thái). Dừng hỏi khi đã có kết quả cuối cùng
// (hết PENDING_PAYMENT) hoặc mã không còn (404); lỗi mạng thì vẫn hỏi tiếp.
// retry: false → không thử lại dồn dập 3 lần, đợi tới lượt hỏi 5 giây sau
export function useGuestPaymentStatus(eventId: number, paymentCode: string) {
  return useQuery({
    queryKey: guestPaymentStatusKey(eventId, paymentCode),
    queryFn: () => fetchGuestPaymentStatus(eventId, paymentCode),
    refetchInterval: (query) => {
      const { data, error } = query.state;
      if (error instanceof HttpError && error.status === 404) return false;
      if (data && data.status !== "PENDING_PAYMENT") return false;
      return PAYMENT_POLL_MS;
    },
    retry: false,
    staleTime: 0,
  });
}

// live = sự kiện đang diễn ra: tự tải lại mỗi 10 giây để HR thấy người vừa check-in (gần như thời gian thực)
export function useEventRegistrations(eventId: number, live = false) {
  return useQuery({
    queryKey: eventRegistrationsKey(eventId),
    queryFn: () => fetchEventRegistrations(eventId),
    refetchInterval: live ? 10_000 : false,
  });
}

// Màn hình chiếu QR. refetchInterval nhận một hàm: TanStack Query hỏi lại sau mỗi lần tải xong
// "bao lâu nữa thì gọi tiếp?" (giống @Scheduled nhưng tự tính lại thời gian chờ mỗi lần):
//   - có mã: gọi lại ngay khi mã hết hạn (expiresAt), nhưng không quá 5 giây để số người check-in luôn mới
//   - lỗi (409 chưa tới giờ / đã kết thúc): 5 giây hỏi lại một lần, tới giờ là màn hình tự hiện mã
export function useCheckInCode(eventId: number) {
  return useQuery({
    queryKey: checkInCodeKey(eventId),
    queryFn: () => fetchCheckInCode(eventId),
    refetchInterval: (query) => untilNextRefresh(query.state.data),
    refetchIntervalInBackground: true, // màn hình chiếu có thể đang ở tab không được chọn
    staleTime: 0,
  });
}

function untilNextRefresh(data: CheckInCodeResponse | undefined): number {
  if (!data) return 5_000;
  // +300ms: chắc chắn server đã sang ô 30 giây mới khi gọi lại (đồng hồ 2 máy lệch nhau một chút)
  const untilExpiry = new Date(data.expiresAt).getTime() - Date.now() + 300;
  return Math.min(5_000, Math.max(1_000, untilExpiry));
}

export function useManualCheckIn(eventId: number) {
  const queryClient = useQueryClient();
  const { message } = App.useApp();

  return useMutation({
    mutationFn: (registrationId: number) =>
      checkInManually(eventId, registrationId),
    onSuccess: (registration) => {
      queryClient.invalidateQueries({
        queryKey: eventRegistrationsKey(eventId),
      });
      queryClient.invalidateQueries({ queryKey: checkInCodeKey(eventId) });
      // Check-in bù sau khi kết thúc → danh sách người tham gia ở màn "Chốt sự kiện" đổi theo.
      // Ghi thẳng khóa (= finalizationKey bên eventQueries) để 2 file không import vòng tròn lẫn nhau
      queryClient.invalidateQueries({ queryKey: ["finalization", eventId] });
      message.success(`Đã check-in: ${registration.fullName}`);
    },
    // vd 409 "Chỉ check-in được khi sự kiện đang diễn ra"
    onError: (err) => message.error(errorMessage(err)),
  });
}

// Đăng ký / hủy xong: danh sách "của tôi" và danh sách đăng ký của sự kiện (trang HR) đều đã cũ → tải lại
// successMessage là hàm khi lời báo tùy kết quả (sự kiện có phí: "đã giữ chỗ" thay vì "đăng ký thành công")
export function useRegistrationMutation<TVariables>(
  mutationFn: (variables: TVariables) => Promise<RegistrationResponse>,
  successMessage: string | ((registration: RegistrationResponse) => string),
) {
  const queryClient = useQueryClient();
  const { message } = App.useApp();

  return useMutation({
    mutationFn,
    onSuccess: (registration) => {
      queryClient.invalidateQueries({ queryKey: MY_REGISTRATIONS_KEY });
      queryClient.invalidateQueries({
        queryKey: eventRegistrationsKey(registration.eventId),
      });
      message.success(
        typeof successMessage === "function"
          ? successMessage(registration)
          : successMessage,
      );
    },
    // vd 409 "Sự kiện đã hết chỗ", "Bạn đã đăng ký sự kiện này rồi"
    onError: (err) => message.error(errorMessage(err)),
  });
}

export function useCancelRegistration() {
  return useRegistrationMutation(
    (registrationId: number) => cancelRegistration(registrationId),
    "Đã hủy đăng ký",
  );
}
