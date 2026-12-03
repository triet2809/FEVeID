import { Route, Routes } from "react-router";
import { RequireAuth } from "./auth/RequireAuth";
import { RequireRole } from "./auth/RequireRole";
import { ROLE_GROUPS } from "./auth/roles";
import { AppLayout } from "./layouts/AppLayout";
import { CheckInPage } from "./pages/CheckInPage";
import { PublicLayout } from "./layouts/PublicLayout";
import { DashboardPage } from "./pages/DashboardPage";
import { DepartmentDetailPage } from "./pages/departments/DepartmentDetailPage";
import { DepartmentListPage } from "./pages/departments/DepartmentListPage";
import { CheckInScreenPage } from "./pages/events/CheckInScreenPage";
import { EventCreatePage } from "./pages/events/EventCreatePage";
import { EventDetailPage } from "./pages/events/EventDetailPage";
import { EventListPage } from "./pages/events/EventListPage";
import { HomePage } from "./pages/HomePage";
import { LeaderboardPage } from "./pages/LeaderboardPage";
import { LoginPage } from "./pages/LoginPage";
import { MemberJourneyPage } from "./pages/members/MemberJourneyPage";
import { MemberListPage } from "./pages/members/MemberListPage";
import { MyJourneyPage } from "./pages/MyJourneyPage";
import { MemberPointsPage } from "./pages/MemberPointsPage";
import { MyEventsPage } from "./pages/MyEventsPage";
import { MyPointsPage } from "./pages/MyPointsPage";
import { NotFoundPage } from "./pages/NotFoundPage";
import { NotificationManagementPage } from "./pages/NotificationManagementPage";
import { NotificationsPage } from "./pages/NotificationsPage";
import { PaymentReconciliationPage } from "./pages/PaymentReconciliationPage";
import { PlaceholderPage } from "./pages/PlaceholderPage";
import { MyProposalsPage } from "./pages/proposals/MyProposalsPage";
import { ProposalCreatePage } from "./pages/proposals/ProposalCreatePage";
import { ProposalDetailPage } from "./pages/proposals/ProposalDetailPage";
import { ProposalReviewPage } from "./pages/proposals/ProposalReviewPage";
import { ProfilePage } from "./pages/ProfilePage";
import { ShopPage } from "./pages/ShopPage";
import { RewardManagementPage } from "./pages/shop/RewardManagementPage";
import { PublicEventDetailPage } from "./pages/public/PublicEventDetailPage";
import { PublicEventListPage } from "./pages/public/PublicEventListPage";
import { RecruitmentPage } from "./pages/public/RecruitmentPage";
import { ApplicationDetailPage } from "./pages/recruitment/ApplicationDetailPage";
import { RecruitmentRoundsPage } from "./pages/recruitment/RecruitmentRoundsPage";
import { RoundApplicationsPage } from "./pages/recruitment/RoundApplicationsPage";
import { RequireRecruitmentAccess } from "./recruitment/RequireRecruitmentAccess";

// Bảng định tuyến (giống các @GetMapping, nhưng chọn TRANG để vẽ). Route lồng nhau = đi qua từng lớp:
//   /app/members → RequireAuth (đã đăng nhập?) → AppLayout (vẽ khung) → RequireRole (đúng role?) → trang
export default function App() {
  return (
    <Routes>
      {/* Khu công khai (Guest) */}
      <Route path="/" element={<HomePage />} />
      <Route path="/login" element={<LoginPage />} />
      {/* Trang sự kiện: khách và member dùng chung (không có RequireAuth); nội dung khác nhau do backend lọc */}
      <Route element={<PublicLayout />}>
        <Route path="/events" element={<PublicEventListPage />} />
        <Route path="/events/:id" element={<PublicEventDetailPage />} />
        <Route path="/recruitment" element={<RecruitmentPage />} />
      </Route>

      {/* Khu nội bộ: mọi URL bắt đầu bằng /app phải đăng nhập */}
      <Route path="/app" element={<RequireAuth />}>
        <Route element={<AppLayout />}>
          {/* index = đúng /app */}
          <Route index element={<DashboardPage />} />
          <Route path="profile" element={<ProfilePage />} />
          <Route path="journey" element={<MyJourneyPage />} />
          <Route path="my-events" element={<MyEventsPage />} />
          <Route path="points" element={<MyPointsPage />} />
          <Route path="shop" element={<ShopPage />} />
          <Route path="notifications" element={<NotificationsPage />} />
          {/* BCN + Trưởng/Phó ban: chức vụ trong ban không phải role nên không dùng RequireRole, trang tự kiểm tra */}
          <Route path="notifications/manage" element={<NotificationManagementPage />} />
          {/* Đề xuất sự kiện: mọi thành viên. Trang chi tiết dùng chung cho người gửi và BCN (backend lọc ai xem được) */}
          <Route path="proposals" element={<MyProposalsPage />} />
          <Route path="proposals/new" element={<ProposalCreatePage />} />
          <Route path="proposals/:id" element={<ProposalDetailPage />} />
          {/* Mở từ link trong QR check-in (không có mục menu) */}
          <Route path="check-in" element={<CheckInPage />} />

          {/* Chỉ HR và Ban Chủ nhiệm */}
          <Route element={<RequireRole roles={ROLE_GROUPS.memberManagers} />}>
            <Route path="members" element={<MemberListPage />} />
            <Route path="members/:id/journey" element={<MemberJourneyPage />} />
            <Route path="terms" element={<PlaceholderPage title="Kỳ học" />} />
            <Route path="member-points" element={<MemberPointsPage />} />
            <Route path="leaderboard" element={<LeaderboardPage />} />
          </Route>

          {/* Quản lý sự kiện: HR và Ban Chủ nhiệm. /app/events/new khớp cả "events/new" lẫn "events/:id";
              React Router tự ưu tiên đường dẫn cố định (new) hơn đường dẫn có tham số (:id) */}
          <Route element={<RequireRole roles={ROLE_GROUPS.eventManagers} />}>
            <Route path="events" element={<EventListPage />} />
            <Route path="events/new" element={<EventCreatePage />} />
            <Route path="events/:id" element={<EventDetailPage />} />
          </Route>

          {/* Các ban: HR và Ban Chủ nhiệm cùng xem; BCN sửa ban, HR gán người (trang tự ẩn nút theo role) */}
          <Route element={<RequireRole roles={ROLE_GROUPS.departmentViewers} />}>
            <Route path="departments" element={<DepartmentListPage />} />
            <Route path="departments/:id" element={<DepartmentDetailPage />} />
          </Route>

          {/* Quản lý shop đổi quà: HR và Ban Chủ nhiệm */}
          <Route element={<RequireRole roles={ROLE_GROUPS.shopManagers} />}>
            <Route path="shop-admin" element={<RewardManagementPage />} />
          </Route>

          {/* Duyệt đề xuất: chỉ Ban Chủ nhiệm. "proposals/review" cố định nên được ưu tiên hơn "proposals/:id" */}
          <Route element={<RequireRole roles={ROLE_GROUPS.proposalReviewers} />}>
            <Route path="proposals/review" element={<ProposalReviewPage />} />
          </Route>

          {/* Tuyển CTV: HR/BCN quản lý, Trưởng/Phó ban chỉ xem đơn vào ban mình (chức vụ trong ban → guard riêng) */}
          <Route element={<RequireRecruitmentAccess />}>
            <Route path="recruitment" element={<RecruitmentRoundsPage />} />
            <Route path="recruitment/rounds/:id" element={<RoundApplicationsPage />} />
            <Route path="recruitment/applications/:id" element={<ApplicationDetailPage />} />
          </Route>

          {/* Đối soát thanh toán chuyển khoản: HR và Ban Chủ nhiệm */}
          <Route element={<RequireRole roles={ROLE_GROUPS.paymentManagers} />}>
            <Route path="payments" element={<PaymentReconciliationPage />} />
          </Route>
        </Route>

        {/* Màn hình chiếu QR: vẫn phải đăng nhập + đúng role, nhưng KHÔNG có AppLayout (không menu) để QR to hết cỡ */}
        <Route element={<RequireRole roles={ROLE_GROUPS.eventManagers} />}>
          <Route
            path="events/:id/check-in-screen"
            element={<CheckInScreenPage />}
          />
        </Route>
      </Route>

      {/* "*" = mọi URL không khớp dòng nào ở trên */}
      <Route path="*" element={<NotFoundPage />} />
    </Routes>
  );
}
