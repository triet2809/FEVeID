import { useNavigate } from "react-router";
import type { NotificationResponse } from "../api/types";
import { useMarkRead } from "./notificationQueries";

// Bấm vào một thông báo: nếu chưa đọc thì đánh dấu đã đọc, rồi đi tới link (nếu có).
// Dùng chung cho chuông và trang Thông báo. onNavigate để chuông đóng popup trước khi chuyển trang
export function useOpenNotification(onNavigate?: () => void) {
  const navigate = useNavigate();
  const markRead = useMarkRead();

  return (notification: NotificationResponse) => {
    if (!notification.read) {
      markRead.mutate({ id: notification.id, read: true });
    }
    if (notification.link) {
      onNavigate?.();
      // link do backend kiểm tra phải là đường dẫn nội bộ ("/app/..."), nên navigate (không reload) là đủ
      navigate(notification.link);
    }
  };
}
