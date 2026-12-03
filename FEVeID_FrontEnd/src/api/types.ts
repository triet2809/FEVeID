import type { components, paths } from "./schema";

// Đặt tên ngắn cho các kiểu sinh từ OpenAPI (schema.d.ts: KHÔNG sửa tay, chạy lại `npm run gen:api`).
// Backend đổi DTO → sinh lại → chỗ nào dùng sai field sẽ báo đỏ khi build (giống đổi record bên Java).
type Schemas = components["schemas"];

export type MemberResponse = Schemas["MemberResponse"];
export type AccountRole = MemberResponse["role"]; // "PRESIDENT" | "HR" | "MEMBER"
export type MemberStatus = MemberResponse["memberStatus"]; // CTV | ACTIVE | INACTIVE | DISQUALIFIED
export type LoginRequest = Schemas["LoginRequest"];
export type ChangePasswordRequest = Schemas["ChangePasswordRequest"];

// Quản lý thành viên (HR tạo tài khoản, đổi trạng thái)
export type CreateAccountRequest = Schemas["CreateAccountRequest"];
export type AccountResponse = Schemas["AccountResponse"];
export type ChangeMemberStatusRequest = Schemas["ChangeMemberStatusRequest"];
export type ChangeMemberRoleRequest = Schemas["ChangeMemberRoleRequest"];

export type EventResponse = Schemas["EventResponse"];
export type EventRequest = Schemas["EventRequest"];
export type EventStatus = EventResponse["status"]; // DRAFT | UPCOMING | ONGOING | COMPLETED | CANCELLED
export type EventVisibility = EventResponse["visibility"];
export type PhaseResponse = Schemas["PhaseResponse"];
export type PhaseRequest = Schemas["PhaseRequest"];
export type PhaseKind = PhaseResponse["kind"]; // UPCOMING | ONGOING | COMPLETED

// Trang sự kiện công khai (khách + member) và đăng ký (Bài 11)
export type PublicEventResponse = Schemas["PublicEventResponse"];
export type RegistrationResponse = Schemas["RegistrationResponse"];
export type RegistrationStatus = RegistrationResponse["status"]; // CONFIRMED | CANCELLED | ...
// Sự kiện có phí (Bài 18): thông tin chuyển khoản + trạng thái cho màn hình QR của khách
export type PaymentInstructions = Schemas["PaymentInstructions"];
export type PaymentStatusResponse = Schemas["PaymentStatusResponse"];
export type GuestRegistrationRequest = Schemas["GuestRegistrationRequest"];
export type MyRegistrationResponse = Schemas["MyRegistrationResponse"];
export type EventRegistrationResponse = Schemas["EventRegistrationResponse"];

// Check-in (Bài 12)
export type CheckInCodeResponse = Schemas["CheckInCodeResponse"];
export type CheckInRequest = Schemas["CheckInRequest"];
export type CheckInResponse = Schemas["CheckInResponse"];

// Điểm hoạt động (Bài 12.4–12.5)
export type PointSummaryResponse = Schemas["PointSummaryResponse"];
export type PointTransactionResponse = Schemas["PointTransactionResponse"];
export type PointTransactionType = PointTransactionResponse["type"]; // ORGANIZE | SUPPORT | ATTEND | ADJUSTMENT | ...
export type PointAdjustmentRequest = Schemas["PointAdjustmentRequest"];
export type TermResponse = Schemas["TermResponse"];
export type LeaderboardEntryResponse = Schemas["LeaderboardEntryResponse"];

// Team sự kiện + chốt sự kiện (Bài 13)
export type EventStaffResponse = Schemas["EventStaffResponse"];
export type StaffAssignmentRequest = Schemas["StaffAssignmentRequest"];
export type StaffRole = EventStaffResponse["role"]; // ORGANIZER | SUPPORTER
export type FinalizationResponse = Schemas["FinalizationResponse"];
export type FinalizationPerson = FinalizationResponse["organizers"][number];
export type FinalizeEventRequest = Schemas["FinalizeEventRequest"];

// Shop đổi quà (Bài 15)
export type ShopResponse = Schemas["ShopResponse"];
export type ShopRewardItem = Schemas["ShopRewardItem"];
export type RewardRequest = Schemas["RewardRequest"];
export type RewardResponse = Schemas["RewardResponse"];
export type RedemptionResponse = Schemas["RedemptionResponse"];
export type RedemptionStatus = RedemptionResponse["status"]; // RESERVED | DELIVERED | CANCELLED

// Personal Journey (Bài 16)
export type JourneyResponse = Schemas["JourneyResponse"];
export type JourneyTimelineItem = Schemas["JourneyTimelineItem"];
export type TimelineKind = JourneyTimelineItem["kind"]; // JOINED | STATUS_CHANGED | ROLE_CHANGED | ...
export type JourneyDepartmentStint = Schemas["JourneyDepartmentStint"];
export type JourneyEvent = Schemas["JourneyEvent"];
export type DepartmentPosition = JourneyDepartmentStint["position"]; // LEADER | VICE_LEADER | MEMBER

// Dashboard (Bài 17.1)
export type MyDashboardResponse = Schemas["MyDashboardResponse"];
export type DepartmentDashboardResponse = Schemas["DepartmentDashboardResponse"];
export type ClubDashboardResponse = Schemas["ClubDashboardResponse"];
export type DashboardEvent = Schemas["DashboardEvent"];
export type MemberStatusCount = Schemas["MemberStatusCount"];

// Thông báo (Bài 17.2)
export type NotificationResponse = Schemas["NotificationResponse"];
export type NotificationPageResponse = Schemas["NotificationPageResponse"];
export type NotificationScope = NotificationResponse["scope"]; // CLUB | DEPARTMENT | PERSONAL
export type NotificationCategory = NotificationResponse["category"]; // GENERAL | EVENT | POINTS | SHOP | MEMBER
export type SentNotificationResponse = Schemas["SentNotificationResponse"];
export type CreateNotificationRequest = Schemas["CreateNotificationRequest"];
export type UpdateNotificationRequest = Schemas["UpdateNotificationRequest"];
export type MarkReadRequest = Schemas["MarkReadRequest"];
export type UnreadCountResponse = Schemas["UnreadCountResponse"];

// Danh sách ban (dùng khi đăng thông báo theo ban)
export type DepartmentResponse = Schemas["DepartmentResponse"];
// Trang "Các ban" (HR/BCN): BCN tạo/sửa ban, HR gán/chuyển/rút thành viên
export type DepartmentRequest = Schemas["DepartmentRequest"];
export type DepartmentOverviewResponse = Schemas["DepartmentOverviewResponse"];
export type DepartmentMemberResponse = Schemas["DepartmentMemberResponse"];
export type AssignDepartmentRequest = Schemas["AssignDepartmentRequest"];
export type MembershipResponse = Schemas["MembershipResponse"];

// Đối soát thanh toán (Bài 18.4)
export type PaymentTransactionResponse = Schemas["PaymentTransactionResponse"];
export type PaymentTransactionPageResponse = Schemas["PaymentTransactionPageResponse"];
export type PaymentRegistrationSummary = Schemas["PaymentRegistrationSummary"];
export type PaymentOutcome = PaymentTransactionResponse["outcome"]; // MATCHED | OVERPAID | UNDERPAID | ...
export type ResolvePaymentRequest = Schemas["ResolvePaymentRequest"];
export type PaymentResolution = ResolvePaymentRequest["resolution"]; // CONFIRMED_REGISTRATION | REFUNDED | NO_ACTION
// Tham số ?filter= là enum trên URL, không có schema riêng → lấy từ phần paths
type PaymentTransactionsQuery = NonNullable<paths["/api/payments/transactions"]["get"]["parameters"]["query"]>;
export type PaymentTransactionFilter = NonNullable<PaymentTransactionsQuery["filter"]>; // NEEDS_REVIEW | RESOLVED | ALL

// Event Proposal (Bài 19)
export type ProposalRequest = Schemas["ProposalRequest"];
export type ProposalResponse = Schemas["ProposalResponse"];
export type ProposalSummaryResponse = Schemas["ProposalSummaryResponse"];
export type ProposalReviewResponse = Schemas["ProposalReviewResponse"];
export type ProposalDecisionRequest = Schemas["ProposalDecisionRequest"];
export type ProposalStatus = ProposalResponse["status"]; // DRAFT | SUBMITTED | UNDER_REVIEW | APPROVED | ...
export type ProposalDecision = ProposalDecisionRequest["decision"]; // APPROVED | REJECTED | REVISION_REQUIRED
type ProposalsQuery = NonNullable<paths["/api/proposals"]["get"]["parameters"]["query"]>;
export type ProposalFilter = NonNullable<ProposalsQuery["filter"]>; // PENDING | REVISION_REQUIRED | DECIDED | ALL

// Tuyển CTV (Bài 20)
export type RoundRequest = Schemas["RoundRequest"];
export type RoundResponse = Schemas["RoundResponse"];
export type PublicRoundResponse = Schemas["PublicRoundResponse"];
export type ApplicationRequest = Schemas["ApplicationRequest"];
export type ApplicationSubmittedResponse = Schemas["ApplicationSubmittedResponse"];
export type ApplicationSummaryResponse = Schemas["ApplicationSummaryResponse"];
export type ApplicationResponse = Schemas["ApplicationResponse"];
export type ApplicationStatusRequest = Schemas["ApplicationStatusRequest"];
export type ApplicationStatus = ApplicationResponse["status"]; // APPLIED | SCREENING | INTERVIEW | PASSED | REJECTED
