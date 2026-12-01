import { api } from "../api/client";
import type {
  CreateNotificationRequest,
  DepartmentResponse,
  NotificationPageResponse,
  SentNotificationResponse,
  UnreadCountResponse,
  UpdateNotificationRequest,
} from "../api/types";

// Mỗi hàm = một endpoint của NotificationController

// ---------- Mọi thành viên ----------

// page bắt đầu từ 0 (kiểu Spring), khác antd Pagination bắt đầu từ 1 → đổi ở trang, không đổi ở đây
export function fetchMyNotifications(
  unread: boolean,
  page: number,
  size: number,
): Promise<NotificationPageResponse> {
  return api.get<NotificationPageResponse>(`/api/notifications/me?unread=${unread}&page=${page}&size=${size}`);
}

export function fetchUnreadCount(): Promise<UnreadCountResponse> {
  return api.get<UnreadCountResponse>("/api/notifications/me/unread-count");
}

export function markNotificationRead(id: number, read: boolean): Promise<void> {
  return api.patch<void>(`/api/notifications/${id}/read`, { read });
}

export function markAllNotificationsRead(): Promise<void> {
  return api.post<void>("/api/notifications/me/read-all");
}

// ---------- Người đăng (BCN, Trưởng/Phó ban) ----------

export function fetchSentNotifications(): Promise<SentNotificationResponse[]> {
  return api.get<SentNotificationResponse[]>("/api/notifications/sent");
}

export function createNotification(request: CreateNotificationRequest): Promise<SentNotificationResponse> {
  return api.post<SentNotificationResponse>("/api/notifications", request);
}

export function updateNotification(id: number, request: UpdateNotificationRequest): Promise<SentNotificationResponse> {
  return api.put<SentNotificationResponse>(`/api/notifications/${id}`, request);
}

export function deleteNotification(id: number): Promise<void> {
  return api.delete<void>(`/api/notifications/${id}`);
}

// Công khai (không cần đăng nhập): dùng cho ô chọn ban khi BCN đăng thông báo theo ban
export function fetchDepartments(): Promise<DepartmentResponse[]> {
  return api.get<DepartmentResponse[]>("/api/departments");
}
