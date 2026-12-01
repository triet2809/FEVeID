import { useQuery } from "@tanstack/react-query";
import { fetchClubDashboard, fetchDepartmentDashboard, fetchMyDashboard } from "./dashboardApi";

// Dashboard ghép số liệu từ gần như mọi module (thành viên, ban, sự kiện, đăng ký, điểm). Thay vì bắt mọi thao tác
// ghi phải invalidate thêm ["dashboard"] (như JOURNEY_KEY), cho dashboard luôn tải lại mỗi lần mở trang:
// staleTime 0 = dữ liệu trong cache coi như cũ ngay → vẫn hiện bản cũ tức thì, đồng thời gọi API lấy bản mới
const DASHBOARD_KEY = ["dashboard"] as const;

export function useMyDashboard() {
  return useQuery({ queryKey: [...DASHBOARD_KEY, "me"], queryFn: fetchMyDashboard, staleTime: 0 });
}

// enabled = false khi người dùng không phải Trưởng/Phó ban → không gọi API (gọi sẽ nhận 403)
export function useDepartmentDashboard(enabled: boolean) {
  return useQuery({
    queryKey: [...DASHBOARD_KEY, "department"],
    queryFn: fetchDepartmentDashboard,
    staleTime: 0,
    enabled,
  });
}

export function useClubDashboard(enabled: boolean) {
  return useQuery({
    queryKey: [...DASHBOARD_KEY, "club"],
    queryFn: fetchClubDashboard,
    staleTime: 0,
    enabled,
  });
}
