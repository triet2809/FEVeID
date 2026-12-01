import { Alert, Flex, Spin, Tabs, Typography } from "antd";
import type { TabsProps } from "antd";
import type { ReactNode } from "react";
import { errorMessage } from "../api/client";
import { ROLE_GROUPS, ROLE_LABELS } from "../auth/roles";
import { useCurrentUser } from "../auth/useMe";
import { ClubDashboard } from "../dashboard/ClubDashboard";
import { useClubDashboard, useDepartmentDashboard, useMyDashboard } from "../dashboard/dashboardQueries";
import { DepartmentDashboard } from "../dashboard/DepartmentDashboard";
import { MyDashboard } from "../dashboard/MyDashboard";

// /app (mọi người): dashboard theo vai trò (requirements 10). Ai cũng có tab "Của tôi"; Trưởng/Phó ban thêm tab ban,
// HR/BCN thêm tab toàn CLB. Mở trang thì tab "lớn" nhất được chọn sẵn (CLB > ban > của tôi)
export function DashboardPage() {
  const me = useCurrentUser();
  const mine = useMyDashboard();

  // Chức vụ trong ban không nằm trong /me (role toàn CLB) mà lấy từ dashboard "của tôi" →
  // phải đợi mine tải xong mới biết có gọi dashboard ban hay không (query phụ thuộc, giống gọi tuần tự 2 service)
  const position = mine.data?.department?.position;
  const isManager = position === "LEADER" || position === "VICE_LEADER";
  const isClubManager = ROLE_GROUPS.memberManagers.includes(me.role);
  const department = useDepartmentDashboard(isManager);
  const club = useClubDashboard(isClubManager);

  const tabs: TabsProps["items"] = [];
  if (isClubManager) {
    tabs.push({ key: "club", label: "Toàn CLB", children: render(club, (data) => <ClubDashboard data={data} />) });
  }
  if (isManager) {
    tabs.push({
      key: "department",
      // Tên ban đã có sẵn chữ "Ban" (vd "Ban Truyền thông") nên không ghép thêm
      label: mine.data?.department?.departmentName,
      children: render(department, (data) => <DepartmentDashboard data={data} />),
    });
  }
  tabs.push({ key: "me", label: "Của tôi", children: render(mine, (data) => <MyDashboard data={data} />) });

  return (
    <Flex vertical gap={8}>
      <Typography.Title level={3} style={{ margin: 0 }}>
        Xin chào, {me.fullName}
      </Typography.Title>
      <Typography.Text type="secondary">Vai trò: {ROLE_LABELS[me.role]}</Typography.Text>
      {/* Chỉ có 1 tab thì khỏi hiện thanh tab. key đổi khi số tab đổi (tab ban hiện ra sau khi mine tải xong)
          → Tabs tạo lại và chọn đúng tab đầu tiên */}
      {tabs.length === 1 ? (
        <div style={{ marginTop: 8 }}>{tabs[0].children}</div>
      ) : (
        <Tabs key={tabs.length} items={tabs} />
      )}
    </Flex>
  );
}

// Ba trạng thái của một query giống nhau ở cả 3 tab: đang tải / lỗi / có dữ liệu
function render<T>(
  query: { isPending: boolean; isError: boolean; error: Error | null; data: T | undefined },
  view: (data: T) => ReactNode,
): ReactNode {
  if (query.isError) return <Alert type="error" title={errorMessage(query.error)} />;
  if (query.data === undefined) return <Spin />;
  return view(query.data);
}
