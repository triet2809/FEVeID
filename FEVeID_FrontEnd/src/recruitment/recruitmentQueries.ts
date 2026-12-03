import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { App } from "antd";
import { errorMessage } from "../api/client";
import { useCurrentUser } from "../auth/useMe";
import { usePosterInfo } from "../notifications/notificationQueries";
import {
  type ApplicationFilters,
  fetchApplication,
  fetchApplications,
  fetchOpenRound,
  fetchRound,
  fetchRounds,
} from "./recruitmentApi";

// ["recruitment", "rounds"] · ["recruitment", "rounds", 3] · ["recruitment", "applications", 3, {...}] ·
// ["recruitment", "application", 12] · ["recruitment", "public"].
// Mọi thao tác sửa đều invalidate cả cụm ["recruitment"]: dữ liệu nhỏ, làm mới hết cho chắc
export const RECRUITMENT_KEY = ["recruitment"] as const;

export function useOpenRound() {
  return useQuery({ queryKey: [...RECRUITMENT_KEY, "public"], queryFn: fetchOpenRound });
}

export function useRounds() {
  return useQuery({ queryKey: [...RECRUITMENT_KEY, "rounds"], queryFn: fetchRounds });
}

export function useRound(id: number) {
  return useQuery({ queryKey: [...RECRUITMENT_KEY, "rounds", id], queryFn: () => fetchRound(id) });
}

// Đơn mới đến bất cứ lúc nào → staleTime 0: mở trang / quay lại tab là hỏi lại
export function useApplications(roundId: number, filters: ApplicationFilters) {
  return useQuery({
    queryKey: [...RECRUITMENT_KEY, "applications", roundId, filters],
    queryFn: () => fetchApplications(roundId, filters),
    staleTime: 0,
  });
}

export function useApplication(id: number) {
  return useQuery({ queryKey: [...RECRUITMENT_KEY, "application", id], queryFn: () => fetchApplication(id) });
}

// Lưu đợt / mở-đóng / đổi trạng thái đơn: xong thì làm mới cả cụm + báo xanh; lỗi hiện message của backend
// (vd 409 "Đang có một đợt tuyển khác mở")
export function useRecruitmentMutation<TVariables, TResult>(
  mutationFn: (variables: TVariables) => Promise<TResult>,
  successMessage: string,
) {
  const queryClient = useQueryClient();
  const { message } = App.useApp();
  return useMutation({
    mutationFn,
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: RECRUITMENT_KEY });
      message.success(successMessage);
    },
    onError: (err) => {
      queryClient.invalidateQueries({ queryKey: RECRUITMENT_KEY });
      message.error(errorMessage(err));
    },
  });
}

// Ai vào được khu Tuyển CTV: HR/BCN quản lý; Trưởng/Phó ban chỉ xem đơn vào ban mình (khớp CAN_VIEW ở backend).
// Chức vụ trong ban không phải role nên không dùng RequireRole được, lấy từ usePosterInfo (dashboard của tôi)
export function useRecruitmentAccess() {
  const me = useCurrentUser();
  const poster = usePosterInfo();
  const canManage = me.role === "HR" || me.role === "PRESIDENT";
  return {
    loading: !canManage && poster.loading,
    canManage,
    canView: canManage || poster.managedDepartment !== undefined,
    managedDepartment: canManage ? undefined : poster.managedDepartment,
  };
}
