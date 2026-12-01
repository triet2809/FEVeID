import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { App } from "antd";
import { errorMessage } from "../api/client";
import type {
  AccountRole,
  CreateAccountRequest,
  MemberStatus,
} from "../api/types";
import { ROLE_LABELS } from "../auth/roles";
import { ME_QUERY_KEY } from "../auth/useMe";
import { JOURNEY_KEY } from "../journey/journeyQueries";
import { MEMBER_STATUS_TAGS } from "./memberLabels";
import {
  changeMemberRole,
  changeMemberStatus,
  createAccount,
  fetchMembers,
} from "./memberApi";

// Một khóa cho cả danh sách thành viên: trang Thành viên, ô chọn người phụ trách, team sự kiện, điểm
// đều đọc chung → tạo tài khoản / đổi trạng thái xong invalidate một lần là mọi nơi cùng mới
export const MEMBERS_KEY = ["members"] as const;

export function useMembers() {
  return useQuery({ queryKey: MEMBERS_KEY, queryFn: fetchMembers });
}

// Tạo xong: danh sách cũ → làm mới. onDone nhận lại request để màn hình hiện email + mật khẩu ban đầu cho HR chép
// (mật khẩu không có trong response và cũng không xem lại được ở đâu nữa).
// Riêng role lấy từ RESPONSE (role backend thật sự đã lưu), không lấy từ form: nếu hai bên lệch nhau
// (vd backend đang chạy bản cũ, bỏ qua field role) thì HR thấy ngay
export function useCreateAccount(
  onDone: (created: CreateAccountRequest) => void,
) {
  const queryClient = useQueryClient();
  const { message } = App.useApp();

  return useMutation({
    mutationFn: createAccount,
    onSuccess: (account, request) => {
      queryClient.invalidateQueries({ queryKey: MEMBERS_KEY });
      onDone({ ...request, role: account.accountRole });
    },
    // vd 409 "Email đã được sử dụng", "Mã số sinh viên đã được sử dụng"
    onError: (err) => message.error(errorMessage(err)),
  });
}

export function useChangeMemberStatus() {
  const queryClient = useQueryClient();
  const { message } = App.useApp();

  return useMutation({
    mutationFn: (vars: { memberId: number; status: MemberStatus }) =>
      changeMemberStatus(vars.memberId, { status: vars.status }),
    onSuccess: (member) => {
      queryClient.invalidateQueries({ queryKey: MEMBERS_KEY });
      // HR tự đổi trạng thái của chính mình → /me (dùng cho menu, hồ sơ) cũng đã cũ
      queryClient.invalidateQueries({ queryKey: ME_QUERY_KEY });
      // Journey có thêm một mốc "đổi trạng thái" (16.1)
      queryClient.invalidateQueries({ queryKey: JOURNEY_KEY });
      message.success(
        `${member.fullName}: ${MEMBER_STATUS_TAGS[member.memberStatus].label}`,
      );
    },
    // vd 409 "Không thể chuyển trạng thái từ DISQUALIFIED sang ACTIVE"
    onError: (err) => message.error(errorMessage(err)),
  });
}

export function useChangeMemberRole() {
  const queryClient = useQueryClient();
  const { message } = App.useApp();

  return useMutation({
    mutationFn: (vars: { memberId: number; role: AccountRole }) =>
      changeMemberRole(vars.memberId, { role: vars.role }),
    onSuccess: (member) => {
      queryClient.invalidateQueries({ queryKey: MEMBERS_KEY });
      queryClient.invalidateQueries({ queryKey: JOURNEY_KEY }); // mốc "đổi vai trò"
      message.success(`${member.fullName}: ${ROLE_LABELS[member.role]}`);
    },
    // vd 409 "CLB phải còn ít nhất một HR", "Không thể tự đổi vai trò của chính mình"
    onError: (err) => message.error(errorMessage(err)),
  });
}
