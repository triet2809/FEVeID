import type { ProposalDecision, ProposalFilter, ProposalStatus } from "../api/types";

// Record<enum>: backend thêm giá trị → sinh lại schema.d.ts → TS báo thiếu ở đây

export const PROPOSAL_STATUS_TAGS: Record<ProposalStatus, { label: string; color: string }> = {
  DRAFT: { label: "Bản nháp", color: "default" },
  SUBMITTED: { label: "Chờ duyệt", color: "blue" },
  UNDER_REVIEW: { label: "Đang xem xét", color: "geekblue" },
  APPROVED: { label: "Đã duyệt", color: "green" },
  REJECTED: { label: "Không duyệt", color: "red" },
  REVISION_REQUIRED: { label: "Cần chỉnh sửa", color: "orange" },
};

export const PROPOSAL_DECISION_LABELS: Record<ProposalDecision, string> = {
  APPROVED: "Duyệt",
  REJECTED: "Từ chối",
  REVISION_REQUIRED: "Yêu cầu chỉnh sửa",
};

export const PROPOSAL_FILTER_LABELS: Record<ProposalFilter, string> = {
  PENDING: "Chờ duyệt",
  REVISION_REQUIRED: "Chờ người gửi sửa",
  DECIDED: "Đã có kết quả",
  ALL: "Tất cả",
};
