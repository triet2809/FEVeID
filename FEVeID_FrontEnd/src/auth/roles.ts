import type { AccountRole } from "../api/types";

// Tên hiển thị cho từng role toàn CLB
export const ROLE_LABELS: Record<AccountRole, string> = {
  MEMBER: "Thành viên",
  HR: "HR",
  PRESIDENT: "Ban Chủ nhiệm",
};

// Nhóm role dùng chung cho CẢ menu lẫn route: sửa một chỗ → menu và chặn URL đổi theo.
// Phải khớp với @PreAuthorize ở backend (backend mới là nơi chặn thật, frontend chỉ để ẩn/hiện cho gọn).
export const ROLE_GROUPS: Record<
  | "all"
  | "memberManagers"
  | "eventManagers"
  | "shopManagers"
  | "paymentManagers"
  | "proposalReviewers"
  | "recruitmentManagers"
  | "departmentViewers"
  | "departmentEditors"
  | "membershipEditors",
  AccountRole[]
> = {
  all: ["MEMBER", "HR", "PRESIDENT"],
  memberManagers: ["HR", "PRESIDENT"], // GET /api/members: hasAnyRole('HR', 'PRESIDENT')
  eventManagers: ["HR", "PRESIDENT"], // EventController: hasAnyRole('HR', 'PRESIDENT')
  shopManagers: ["HR", "PRESIDENT"], // RewardController, RedemptionManagementController: hasAnyRole('HR', 'PRESIDENT')
  paymentManagers: ["HR", "PRESIDENT"], // PaymentReconciliationController: hasAnyRole('HR', 'PRESIDENT')
  proposalReviewers: ["PRESIDENT"], // ProposalController (duyệt): hasRole('PRESIDENT'); HR không xem đề xuất (chốt 03/12)
  // Recruitment*Controller: hasAnyRole('HR', 'PRESIDENT'); Trưởng/Phó ban chỉ xem (RequireRecruitmentAccess)
  recruitmentManagers: ["HR", "PRESIDENT"],
  departmentViewers: ["HR", "PRESIDENT"], // GET /api/departments/overview, /{id}/members: hasAnyRole('HR', 'PRESIDENT')
  departmentEditors: ["PRESIDENT"], // DepartmentController tạo/sửa: hasRole('PRESIDENT')
  membershipEditors: ["HR"], // DepartmentMembershipController gán/rút: hasRole('HR')
};
