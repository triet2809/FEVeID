import {
  ApartmentOutlined,
  AuditOutlined,
  BellOutlined,
  BulbOutlined,
  CalendarOutlined,
  CarryOutOutlined,
  CrownOutlined,
  DashboardOutlined,
  GiftOutlined,
  GlobalOutlined,
  HistoryOutlined,
  LogoutOutlined,
  NotificationOutlined,
  ScheduleOutlined,
  ShopOutlined,
  SolutionOutlined,
  StarOutlined,
  TeamOutlined,
  TransactionOutlined,
  TrophyOutlined,
  UserOutlined,
} from "@ant-design/icons";
import { Button, Layout, Menu, Space, Tag, Typography } from "antd";
import type { ReactNode } from "react";
import { Outlet, useLocation, useNavigate } from "react-router";
import type { AccountRole } from "../api/types";
import { ROLE_GROUPS, ROLE_LABELS } from "../auth/roles";
import { useLogout } from "../auth/useLogout";
import { useCurrentUser } from "../auth/useMe";
import { NotificationBell } from "../notifications/NotificationBell";
import { usePosterInfo } from "../notifications/notificationQueries";

type MenuEntry = {
  path: string;
  label: string;
  icon: ReactNode;
  roles: AccountRole[]; // role nào thấy mục này
  posterOnly?: boolean; // chỉ người được đăng thông báo (BCN, Trưởng/Phó ban): chức vụ ban không phải role nên lọc riêng
  managersToo?: boolean; // Trưởng/Phó ban cũng thấy dù role không nằm trong roles (vd xem đơn ứng tuyển vào ban mình)
};

// Danh sách mục menu của khu nội bộ. Thêm trang mới: thêm 1 dòng ở đây + 1 <Route> trong App.tsx
// (dùng CÙNG nhóm role trong ROLE_GROUPS để menu và chặn URL luôn khớp nhau).
const MENU: MenuEntry[] = [
  { path: "/app", label: "Tổng quan", icon: <DashboardOutlined />, roles: ROLE_GROUPS.all },
  { path: "/app/profile", label: "Hồ sơ của tôi", icon: <UserOutlined />, roles: ROLE_GROUPS.all },
  { path: "/app/journey", label: "Hành trình của tôi", icon: <HistoryOutlined />, roles: ROLE_GROUPS.all },
  { path: "/app/my-events", label: "Sự kiện của tôi", icon: <ScheduleOutlined />, roles: ROLE_GROUPS.all },
  { path: "/app/points", label: "Điểm của tôi", icon: <StarOutlined />, roles: ROLE_GROUPS.all },
  { path: "/app/shop", label: "Đổi quà", icon: <GiftOutlined />, roles: ROLE_GROUPS.all },
  { path: "/app/proposals", label: "Đề xuất sự kiện", icon: <BulbOutlined />, roles: ROLE_GROUPS.all },
  { path: "/app/notifications", label: "Thông báo", icon: <BellOutlined />, roles: ROLE_GROUPS.all },
  { path: "/app/notifications/manage", label: "Đăng thông báo", icon: <NotificationOutlined />, roles: ROLE_GROUPS.all, posterOnly: true },
  // Ra khu công khai (PublicLayout, có nút "Khu thành viên" để quay lại)
  { path: "/events", label: "Sự kiện CLB", icon: <GlobalOutlined />, roles: ROLE_GROUPS.all },
  { path: "/app/members", label: "Thành viên", icon: <TeamOutlined />, roles: ROLE_GROUPS.memberManagers },
  { path: "/app/departments", label: "Các ban", icon: <ApartmentOutlined />, roles: ROLE_GROUPS.departmentViewers },
  { path: "/app/terms", label: "Kỳ học", icon: <CalendarOutlined />, roles: ROLE_GROUPS.memberManagers },
  { path: "/app/member-points", label: "Điểm thành viên", icon: <TrophyOutlined />, roles: ROLE_GROUPS.memberManagers },
  { path: "/app/leaderboard", label: "Bảng xếp hạng", icon: <CrownOutlined />, roles: ROLE_GROUPS.memberManagers },
  { path: "/app/events", label: "Sự kiện", icon: <CarryOutOutlined />, roles: ROLE_GROUPS.eventManagers },
  { path: "/app/shop-admin", label: "Quản lý shop", icon: <ShopOutlined />, roles: ROLE_GROUPS.shopManagers },
  { path: "/app/payments", label: "Đối soát thanh toán", icon: <TransactionOutlined />, roles: ROLE_GROUPS.paymentManagers },
  { path: "/app/proposals/review", label: "Duyệt đề xuất", icon: <AuditOutlined />, roles: ROLE_GROUPS.proposalReviewers },
  { path: "/app/recruitment", label: "Tuyển CTV", icon: <SolutionOutlined />, roles: ROLE_GROUPS.recruitmentManagers, managersToo: true },
];

// Mục menu ứng với URL hiện tại: /app/events/12 vẫn tô đậm "Sự kiện".
// Lấy mục có path DÀI NHẤT là tiền tố của URL (nếu không, "/app" sẽ khớp với mọi trang)
function selectedMenuKey(pathname: string): string {
  const matches = MENU.filter((entry) => pathname === entry.path || pathname.startsWith(`${entry.path}/`));
  return matches.reduce((best, entry) => (entry.path.length > best.length ? entry.path : best), "/app");
}

// Khung chung cho mọi trang đã đăng nhập: menu bên trái, thanh trên (tên + role + đăng xuất), nội dung ở giữa
export function AppLayout() {
  const me = useCurrentUser();
  const logout = useLogout();
  const poster = usePosterInfo();
  const navigate = useNavigate();
  const location = useLocation();

  // Lọc menu theo role rồi đổi sang dạng antd Menu cần ({ key, icon, label })
  const isManager = poster.managedDepartment !== undefined;
  const items = MENU.filter(
    (entry) =>
      (entry.roles.includes(me.role) || (entry.managersToo && isManager)) && (!entry.posterOnly || poster.canPost),
  ).map((entry) => ({
    key: entry.path,
    icon: entry.icon,
    label: entry.label,
  }));

  return (
    <Layout style={{ minHeight: "100vh" }}>
      {/* breakpoint="lg": màn hình nhỏ hơn 992px (điện thoại) thì menu tự thu lại, có nút mở */}
      <Layout.Sider theme="light" breakpoint="lg" collapsedWidth={0}>
        <Typography.Title level={4} style={{ padding: "16px 24px", margin: 0 }}>
          FEVeID
        </Typography.Title>
        <Menu
          mode="inline"
          items={items}
          selectedKeys={[selectedMenuKey(location.pathname)]} // tô đậm mục đúng với URL hiện tại
          onClick={({ key }) => navigate(key)} // key chính là path
        />
      </Layout.Sider>

      <Layout>
        <Layout.Header
          style={{
            display: "flex",
            justifyContent: "flex-end",
            alignItems: "center",
            borderBottom: "1px solid #e5e7eb",
          }}
        >
          <Space>
            <NotificationBell />
            <Typography.Text strong>{me.fullName}</Typography.Text>
            <Tag color="purple">{ROLE_LABELS[me.role]}</Tag>
            <Button icon={<LogoutOutlined />} onClick={logout}>
              Đăng xuất
            </Button>
          </Space>
        </Layout.Header>

        <Layout.Content>
          <div className="page">
            {/* Outlet = chỗ trống để trang con (Dashboard, Profile...) hiện vào */}
            <Outlet />
          </div>
        </Layout.Content>
      </Layout>
    </Layout>
  );
}
