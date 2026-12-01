import { api } from "../api/client";
import type {
  ClubDashboardResponse,
  DepartmentDashboardResponse,
  MyDashboardResponse,
} from "../api/types";

// Mỗi hàm = một endpoint của DashboardController bên backend

export function fetchMyDashboard(): Promise<MyDashboardResponse> {
  return api.get<MyDashboardResponse>("/api/dashboard/me");
}

// Chỉ Trưởng/Phó ban (không phải ai cũng gọi được → 403)
export function fetchDepartmentDashboard(): Promise<DepartmentDashboardResponse> {
  return api.get<DepartmentDashboardResponse>("/api/dashboard/department");
}

// Chỉ HR/BCN
export function fetchClubDashboard(): Promise<ClubDashboardResponse> {
  return api.get<ClubDashboardResponse>("/api/dashboard/club");
}
