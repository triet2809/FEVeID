import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { App } from "antd";
import { errorMessage } from "../api/client";
import type { CreateAccountRequest, MemberStatus } from "../api/types";
import { ME_QUERY_KEY } from "../auth/useMe";
import { MEMBER_STATUS_TAGS } from "./memberLabels";
import { changeMemberStatus, createAccount, fetchMembers } from "./memberApi";

// Một khóa cho cả danh sách thành viên: trang Thành viên, ô chọn người phụ trách, team sự kiện, điểm
// đều đọc chung → tạo tài khoản / đổi trạng thái xong invalidate một lần là mọi nơi cùng mới
export const MEMBERS_KEY = ["members"] as const;

export function useMembers() {
  return useQuery({ queryKey: MEMBERS_KEY, queryFn: fetchMembers });
}

// Tạo xong: danh sách cũ → làm mới. onDone nhận lại request để màn hình hiện email + mật khẩu ban đầu cho HR chép
// (mật khẩu không có trong response và cũng không xem lại được ở đâu nữa)
export function useCreateAccount(
  onDone: (request: CreateAccountRequest) => void,
) {
  const queryClient = useQueryClient();
  const { message } = App.useApp();

  return useMutation({
    mutationFn: createAccount,
    onSuccess: (_account, request) => {
      queryClient.invalidateQueries({ queryKey: MEMBERS_KEY });
      onDone(request);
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
      message.success(
        `${member.fullName}: ${MEMBER_STATUS_TAGS[member.memberStatus].label}`,
      );
    },
    // vd 409 "Không thể chuyển trạng thái từ DISQUALIFIED sang ACTIVE"
    onError: (err) => message.error(errorMessage(err)),
  });
}
