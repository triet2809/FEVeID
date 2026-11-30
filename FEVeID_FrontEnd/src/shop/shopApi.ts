import { api, downloadFile } from "../api/client";
import type {
  RedemptionResponse,
  RedemptionStatus,
  RewardRequest,
  RewardResponse,
  ShopResponse,
} from "../api/types";

// Mỗi hàm = một endpoint bên backend (ShopController, RewardController, RedemptionManagementController)

// ---------- Member ----------

// Các gian hàng đang mở + số dư điểm của tôi trong từng kỳ
export function fetchShops(): Promise<ShopResponse[]> {
  return api.get<ShopResponse[]>("/api/shop");
}

export function redeemReward(rewardId: number): Promise<RedemptionResponse> {
  return api.post<RedemptionResponse>(`/api/rewards/${rewardId}/redemptions`);
}

// Member hủy lượt của mình, HR/BCN hủy giúp: cùng một endpoint, backend tự phân biệt
export function cancelRedemption(id: number): Promise<RedemptionResponse> {
  return api.post<RedemptionResponse>(`/api/redemptions/${id}/cancel`);
}

export function fetchMyRedemptions(): Promise<RedemptionResponse[]> {
  return api.get<RedemptionResponse[]>("/api/redemptions/me");
}

// ---------- HR/BCN: phần quà ----------

export function fetchRewards(termId: number): Promise<RewardResponse[]> {
  return api.get<RewardResponse[]>(`/api/terms/${termId}/rewards`);
}

export function createReward(
  termId: number,
  request: RewardRequest,
): Promise<RewardResponse> {
  return api.post<RewardResponse>(`/api/terms/${termId}/rewards`, request);
}

export function updateReward(
  id: number,
  request: RewardRequest,
): Promise<RewardResponse> {
  return api.put<RewardResponse>(`/api/rewards/${id}`, request);
}

export function changeRewardVisibility(
  id: number,
  hidden: boolean,
): Promise<RewardResponse> {
  return api.patch<RewardResponse>(`/api/rewards/${id}/visibility`, { hidden });
}

// multipart, part tên "file" (giống uploadBanner của sự kiện)
export function uploadRewardImage(id: number, file: File): Promise<RewardResponse> {
  const form = new FormData();
  form.append("file", file);
  return api.upload<RewardResponse>(`/api/rewards/${id}/image`, form);
}

export function deleteRewardImage(id: number): Promise<RewardResponse> {
  return api.delete<RewardResponse>(`/api/rewards/${id}/image`);
}

// ---------- HR/BCN: đăng ký nhận quà ----------

// status undefined = mọi trạng thái
export function fetchTermRedemptions(
  termId: number,
  status?: RedemptionStatus,
): Promise<RedemptionResponse[]> {
  const query = status ? `?status=${status}` : "";
  return api.get<RedemptionResponse[]>(`/api/terms/${termId}/redemptions${query}`);
}

export function deliverRedemption(id: number): Promise<RedemptionResponse> {
  return api.post<RedemptionResponse>(`/api/redemptions/${id}/deliver`);
}

export function exportTermRedemptions(termId: number): Promise<void> {
  return downloadFile(`/api/terms/${termId}/redemptions/export`, "doi-qua.csv");
}
