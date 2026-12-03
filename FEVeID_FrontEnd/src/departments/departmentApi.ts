import { api } from "../api/client";
import type {
  AssignDepartmentRequest,
  DepartmentMemberResponse,
  DepartmentOverviewResponse,
  DepartmentRequest,
  DepartmentResponse,
  MembershipResponse,
} from "../api/types";

// Mỗi hàm = một endpoint của DepartmentController / DepartmentMembershipController

// HR/BCN: các ban kèm số thành viên + trưởng ban
export function fetchDepartmentOverview(): Promise<DepartmentOverviewResponse[]> {
  return api.get<DepartmentOverviewResponse[]>("/api/departments/overview");
}

export function fetchDepartment(id: number): Promise<DepartmentResponse> {
  return api.get<DepartmentResponse>(`/api/departments/${id}`);
}

// Chỉ BCN
export function createDepartment(request: DepartmentRequest): Promise<DepartmentResponse> {
  return api.post<DepartmentResponse>("/api/departments", request);
}

export function updateDepartment(id: number, request: DepartmentRequest): Promise<DepartmentResponse> {
  return api.put<DepartmentResponse>(`/api/departments/${id}`, request);
}

// Trưởng ban → Phó ban → Thành viên, rồi theo tên (backend sắp sẵn)
export function fetchDepartmentMembers(departmentId: number): Promise<DepartmentMemberResponse[]> {
  return api.get<DepartmentMemberResponse[]>(`/api/departments/${departmentId}/members`);
}

// Chỉ HR. Gán vào ban / chuyển ban / đổi chức vụ đều là API này (đóng ban cũ nếu có, mở ban mới)
export function assignDepartment(memberId: number, request: AssignDepartmentRequest): Promise<MembershipResponse> {
  return api.put<MembershipResponse>(`/api/members/${memberId}/department`, request);
}

export function removeFromDepartment(memberId: number): Promise<void> {
  return api.delete<void>(`/api/members/${memberId}/department`);
}
