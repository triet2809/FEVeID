import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { App } from "antd";
import { errorMessage } from "../api/client";
import type { RedemptionStatus } from "../api/types";
import { POINTS_KEY } from "../points/pointQueries";
import {
  fetchMyRedemptions,
  fetchRewards,
  fetchShops,
  fetchTermRedemptions,
} from "./shopApi";

// Khóa cache (giống tên cache trong @Cacheable):
//   ["shop"]                              → các gian hàng đang mở (member)
//   ["redemptions", "me"]                 → quà của tôi
//   ["redemptions", "term", 3, status]    → đăng ký nhận quà của kỳ 3 (HR)
//   ["rewards", 3]                        → quà của kỳ 3 (HR)
export const SHOP_KEY = ["shop"] as const;
export const REDEMPTIONS_KEY = ["redemptions"] as const;
export const REWARDS_KEY = ["rewards"] as const;

export function useShops() {
  return useQuery({ queryKey: SHOP_KEY, queryFn: fetchShops });
}

export function useMyRedemptions() {
  return useQuery({ queryKey: [...REDEMPTIONS_KEY, "me"], queryFn: fetchMyRedemptions });
}

// termId undefined = chưa chọn kỳ → chưa gọi API
export function useRewards(termId: number | undefined) {
  return useQuery({
    queryKey: [...REWARDS_KEY, termId],
    queryFn: () => fetchRewards(termId!),
    enabled: termId !== undefined,
  });
}

export function useTermRedemptions(termId: number | undefined, status?: RedemptionStatus) {
  return useQuery({
    queryKey: [...REDEMPTIONS_KEY, "term", termId, status],
    queryFn: () => fetchTermRedemptions(termId!, status),
    enabled: termId !== undefined,
  });
}

// Mọi thao tác ở shop đều đụng nhiều thứ cùng lúc (giống 1 @Transactional sửa nhiều bảng):
// đổi quà → điểm giảm + số còn lại giảm + "quà của tôi" thêm dòng + danh sách của HR thêm dòng.
// Thay vì nhớ từng khóa, làm mới cả cụm: vài request GET nhỏ, đổi lại không bao giờ hiện số cũ
export function useShopMutation<TVariables>(
  mutationFn: (variables: TVariables) => Promise<unknown>,
  successMessage: string,
  onDone?: () => void,
) {
  const queryClient = useQueryClient();
  const { message } = App.useApp();

  return useMutation({
    mutationFn,
    onSuccess: () => {
      for (const queryKey of [SHOP_KEY, REDEMPTIONS_KEY, REWARDS_KEY, POINTS_KEY]) {
        queryClient.invalidateQueries({ queryKey });
      }
      message.success(successMessage);
      onDone?.();
    },
    // vd 409 "Phần quà đã hết": người khác vừa đổi món cuối. Danh sách cũng nên làm mới để thấy "hết"
    onError: (err) => {
      queryClient.invalidateQueries({ queryKey: SHOP_KEY });
      message.error(errorMessage(err));
    },
  });
}
