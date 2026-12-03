import { Button, Result, Spin } from "antd";
import { Link, Outlet } from "react-router";
import { useRecruitmentAccess } from "./recruitmentQueries";

// Như RequireRole nhưng cho khu Tuyển CTV: HR/BCN, hoặc Trưởng/Phó ban (chức vụ trong ban, không phải role).
// Chỉ để trải nghiệm; backend vẫn chặn thật bằng @PreAuthorize
export function RequireRecruitmentAccess() {
  const access = useRecruitmentAccess();

  if (access.loading) {
    return <Spin size="large" style={{ display: "block", margin: "64px auto" }} />;
  }
  if (!access.canView) {
    return (
      <Result
        status="403"
        title="403"
        subTitle="Bạn không có quyền xem trang này."
        extra={
          <Link to="/app">
            <Button type="primary">Về trang tổng quan</Button>
          </Link>
        }
      />
    );
  }
  return <Outlet />;
}
