import {
  CrownOutlined,
  FlagOutlined,
  LogoutOutlined,
  StarOutlined,
  TeamOutlined,
  UserAddOutlined,
} from "@ant-design/icons";
import { Tag } from "antd";
import type { ReactNode } from "react";
import type { AccountRole, DepartmentPosition, JourneyTimelineItem, MemberStatus } from "../api/types";
import { ROLE_LABELS } from "../auth/roles";
import { MEMBER_STATUS_TAGS } from "../members/memberLabels";
import { POINT_TYPE_TAGS } from "../points/pointLabels";

// Chức vụ trong ban (DepartmentPosition bên backend)
export const POSITION_LABELS: Record<DepartmentPosition, string> = {
  LEADER: "Trưởng ban",
  VICE_LEADER: "Phó ban",
  MEMBER: "Thành viên",
};

// fromValue/toValue là chuỗi (tên enum) vì một cột dùng chung cho cả vai trò lẫn trạng thái → tra nhãn theo loại.
// Không tìm thấy (backend thêm giá trị mới mà frontend chưa biết) thì hiện nguyên chuỗi, không vỡ trang
const statusLabel = (value?: string) =>
  (value && MEMBER_STATUS_TAGS[value as MemberStatus]?.label) ?? value ?? "";
const roleLabel = (value?: string) => (value && ROLE_LABELS[value as AccountRole]) ?? value ?? "";

type TimelineView = { text: ReactNode; color: string; icon: ReactNode };

// Một mốc từ backend (chỉ có dữ liệu) → câu hiển thị + màu + biểu tượng.
// Giống một "presenter": backend không ghép câu tiếng Việt, mọi chữ hiển thị nằm ở frontend
export function describeTimelineItem(item: JourneyTimelineItem): TimelineView {
  switch (item.kind) {
    case "JOINED":
      return { text: "Gia nhập CLB", color: "blue", icon: <UserAddOutlined /> };
    case "STATUS_CHANGED":
      return {
        text: `Trạng thái: ${statusLabel(item.fromValue)} → ${statusLabel(item.toValue)}`,
        color: item.toValue === "DISQUALIFIED" ? "red" : "green",
        icon: <FlagOutlined />,
      };
    case "ROLE_CHANGED":
      return {
        text:
          item.toValue === "MEMBER"
            ? `Thôi vai trò ${roleLabel(item.fromValue)}`
            : `Trở thành ${roleLabel(item.toValue)}`,
        color: "purple",
        icon: <CrownOutlined />,
      };
    case "DEPARTMENT_JOINED":
      return {
        text: `Vào ban ${item.departmentName} (${item.position ? POSITION_LABELS[item.position] : ""})`,
        color: "cyan",
        icon: <TeamOutlined />,
      };
    case "DEPARTMENT_LEFT":
      return {
        text: `Rời ban ${item.departmentName} (${item.position ? POSITION_LABELS[item.position] : ""})`,
        color: "gray",
        icon: <LogoutOutlined />,
      };
    case "EVENT": {
      const role = item.eventRole ? POINT_TYPE_TAGS[item.eventRole] : undefined;
      return {
        text: (
          <>
            {role?.label ?? "Tham gia"} sự kiện <strong>{item.eventName}</strong>{" "}
            <Tag color="green">+{item.points} điểm</Tag>
          </>
        ),
        color: "orange",
        icon: <StarOutlined />,
      };
    }
  }
}
