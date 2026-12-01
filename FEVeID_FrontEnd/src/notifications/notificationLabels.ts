import type { NotificationCategory, NotificationScope } from "../api/types";

export const CATEGORY_LABELS: Record<NotificationCategory, string> = {
  GENERAL: "Chung",
  EVENT: "Sự kiện",
  POINTS: "Điểm",
  SHOP: "Đổi quà",
  MEMBER: "Thành viên",
};

export const CATEGORY_COLORS: Record<NotificationCategory, string> = {
  GENERAL: "default",
  EVENT: "blue",
  POINTS: "gold",
  SHOP: "magenta",
  MEMBER: "purple",
};

export const SCOPE_LABELS: Record<NotificationScope, string> = {
  CLUB: "Toàn CLB",
  DEPARTMENT: "Theo ban",
  PERSONAL: "Cá nhân",
};

// "Toàn CLB", "Ban Truyền thông, Ban Nhân sự", "Cá nhân"
export function describeAudience(scope: NotificationScope, departmentNames: string[]): string {
  if (scope === "DEPARTMENT" && departmentNames.length > 0) {
    return departmentNames.join(", ");
  }
  return SCOPE_LABELS[scope];
}
