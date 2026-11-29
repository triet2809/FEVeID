import { api } from "../api/client";
import type {
  AccountResponse,
  ChangeMemberStatusRequest,
  CreateAccountRequest,
  MemberResponse,
} from "../api/types";

// Mỗi hàm = một endpoint bên backend (MemberController, AccountController)

// HR/BCN. Dùng cho trang Thành viên và các ô chọn người (phụ trách sự kiện, team, điểm)
export function fetchMembers(): Promise<MemberResponse[]> {
  return api.get<MemberResponse[]>("/api/members");
}

// Chỉ HR. Tạo tài khoản đăng nhập + hồ sơ thành viên (trạng thái CTV, role MEMBER)
export function createAccount(
  request: CreateAccountRequest,
): Promise<AccountResponse> {
  return api.post<AccountResponse>("/api/accounts/register", request);
}

// Chỉ HR. Backend kiểm tra luật chuyển trạng thái (MemberStatus.canTransitionTo)
export function changeMemberStatus(
  memberId: number,
  request: ChangeMemberStatusRequest,
): Promise<MemberResponse> {
  return api.patch<MemberResponse>(`/api/members/${memberId}/status`, request);
}
