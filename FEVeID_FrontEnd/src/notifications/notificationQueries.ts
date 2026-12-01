import { keepPreviousData, useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { App } from "antd";
import { errorMessage } from "../api/client";
import type { CreateNotificationRequest, UpdateNotificationRequest } from "../api/types";
import { useCurrentUser } from "../auth/useMe";
import { useMyDashboard } from "../dashboard/dashboardQueries";
import {
  createNotification,
  deleteNotification,
  fetchDepartments,
  fetchMyNotifications,
  fetchSentNotifications,
  fetchUnreadCount,
  markAllNotificationsRead,
  markNotificationRead,
  updateNotification,
} from "./notificationApi";

// Mọi khóa đều bắt đầu bằng "notifications":
//   ["notifications", "me", unread, page, size]  → hộp thư (chuông lấy 5 cái mới nhất, trang Thông báo lấy từng trang)
//   ["notifications", "unread-count"]            → số hiện trên chuông
//   ["notifications", "sent"]                    → thông báo tôi đã đăng
// Đọc/chưa đọc/đăng/sửa/xóa đều làm đổi nhiều khóa cùng lúc (danh sách + số chưa đọc) →
// mọi thao tác invalidate cả cụm cho đơn giản (vài request GET nhỏ)
export const NOTIFICATIONS_KEY = ["notifications"] as const;

// Thông báo do NGƯỜI KHÁC tạo ra (hệ thống, BCN) nên trình duyệt không tự biết có cái mới: hỏi lại mỗi 60 giây,
// và khi người dùng quay lại tab (refetchOnWindowFocus) nếu dữ liệu đã cũ quá 30 giây
export function useUnreadCount() {
  return useQuery({
    queryKey: [...NOTIFICATIONS_KEY, "unread-count"],
    queryFn: fetchUnreadCount,
    staleTime: 30_000,
    refetchInterval: 60_000,
  });
}

// enabled = false: chuông chỉ tải 5 thông báo khi người dùng mở popup
// placeholderData: đổi trang/đổi tab thì giữ danh sách cũ trên màn hình tới khi trang mới về (không nháy trắng)
export function useMyNotifications(unread: boolean, page: number, size: number, enabled = true) {
  return useQuery({
    queryKey: [...NOTIFICATIONS_KEY, "me", unread, page, size],
    queryFn: () => fetchMyNotifications(unread, page, size),
    enabled,
    staleTime: 0,
    placeholderData: keepPreviousData,
  });
}

export function useSentNotifications(enabled: boolean) {
  return useQuery({
    queryKey: [...NOTIFICATIONS_KEY, "sent"],
    queryFn: fetchSentNotifications,
    enabled,
    staleTime: 0,
  });
}

export function useDepartments(enabled: boolean) {
  return useQuery({ queryKey: ["departments"], queryFn: fetchDepartments, enabled });
}

export function useMarkRead() {
  const queryClient = useQueryClient();
  const { message } = App.useApp();
  return useMutation({
    mutationFn: (vars: { id: number; read: boolean }) => markNotificationRead(vars.id, vars.read),
    onSuccess: () => queryClient.invalidateQueries({ queryKey: NOTIFICATIONS_KEY }),
    // vd 404: thông báo vừa bị người đăng xóa
    onError: (err) => {
      queryClient.invalidateQueries({ queryKey: NOTIFICATIONS_KEY });
      message.error(errorMessage(err));
    },
  });
}

export function useMarkAllRead() {
  const queryClient = useQueryClient();
  const { message } = App.useApp();
  return useMutation({
    mutationFn: markAllNotificationsRead,
    onSuccess: () => queryClient.invalidateQueries({ queryKey: NOTIFICATIONS_KEY }),
    onError: (err) => message.error(errorMessage(err)),
  });
}

// Đăng (id = undefined) hoặc sửa (có id): cùng một hook vì cùng một việc làm mới + báo kết quả
export function useSaveNotification(onDone: () => void) {
  const queryClient = useQueryClient();
  const { message } = App.useApp();
  return useMutation({
    mutationFn: (vars: { id?: number; request: CreateNotificationRequest | UpdateNotificationRequest }) =>
      vars.id === undefined
        ? createNotification(vars.request as CreateNotificationRequest)
        : updateNotification(vars.id, vars.request as UpdateNotificationRequest),
    onSuccess: (_saved, vars) => {
      queryClient.invalidateQueries({ queryKey: NOTIFICATIONS_KEY });
      message.success(vars.id === undefined ? "Đã đăng thông báo" : "Đã lưu thông báo");
      onDone();
    },
    // vd 403 "Trưởng/Phó ban chỉ đăng cho ban của mình", 400 đường dẫn không hợp lệ
    onError: (err) => message.error(errorMessage(err)),
  });
}

export function useDeleteNotification() {
  const queryClient = useQueryClient();
  const { message } = App.useApp();
  return useMutation({
    mutationFn: deleteNotification,
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: NOTIFICATIONS_KEY });
      message.success("Đã xóa thông báo");
    },
    onError: (err) => message.error(errorMessage(err)),
  });
}

export type PosterInfo = {
  loading: boolean; // chưa biết chắc (đang tải chức vụ trong ban)
  isPresident: boolean;
  managedDepartment?: { id: number; name: string }; // có = Trưởng/Phó ban của ban này
  canPost: boolean;
};

// Ai được đăng thông báo (khớp NotificationServiceImpl.requirePoster): BCN, hoặc Trưởng/Phó ban.
// Chức vụ trong ban không nằm trong /me nên lấy từ dashboard "của tôi" (cùng cách DashboardPage biết ai là Trưởng ban).
// Backend vẫn kiểm tra lại mọi lần đăng: đây chỉ để ẩn/hiện menu và nút
export function usePosterInfo(): PosterInfo {
  const me = useCurrentUser();
  const mine = useMyDashboard();
  const isPresident = me.role === "PRESIDENT";
  const department = mine.data?.department;
  const isManager = department?.position === "LEADER" || department?.position === "VICE_LEADER";
  return {
    loading: !isPresident && mine.isPending,
    isPresident,
    managedDepartment: isManager ? { id: department.departmentId, name: department.departmentName } : undefined,
    canPost: isPresident || isManager,
  };
}
