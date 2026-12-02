import { api, downloadFile } from "../api/client";
import type {
  ApplicationRequest,
  ApplicationResponse,
  ApplicationStatus,
  ApplicationStatusRequest,
  ApplicationSubmittedResponse,
  ApplicationSummaryResponse,
  PublicRoundResponse,
  RoundRequest,
  RoundResponse,
} from "../api/types";

// Mỗi hàm = một endpoint của PublicRecruitmentController / RecruitmentRoundController / RecruitmentApplicationController

// ---------- Khách ----------

// 204 (không có đợt nào mở) → apiFetch trả undefined → đổi thành null cho dễ kiểm tra
export async function fetchOpenRound(): Promise<PublicRoundResponse | null> {
  return (await api.get<PublicRoundResponse | undefined>("/api/public/recruitment")) ?? null;
}

export function submitApplication(request: ApplicationRequest): Promise<ApplicationSubmittedResponse> {
  return api.post<ApplicationSubmittedResponse>("/api/public/recruitment/applications", request);
}

// ---------- Đợt tuyển (HR/BCN; Trưởng/Phó ban chỉ xem) ----------

export function fetchRounds(): Promise<RoundResponse[]> {
  return api.get<RoundResponse[]>("/api/recruitment/rounds");
}

export function fetchRound(id: number): Promise<RoundResponse> {
  return api.get<RoundResponse>(`/api/recruitment/rounds/${id}`);
}

export function createRound(request: RoundRequest): Promise<RoundResponse> {
  return api.post<RoundResponse>("/api/recruitment/rounds", request);
}

export function updateRound(id: number, request: RoundRequest): Promise<RoundResponse> {
  return api.put<RoundResponse>(`/api/recruitment/rounds/${id}`, request);
}

export function changeRoundOpen(id: number, open: boolean): Promise<RoundResponse> {
  return api.patch<RoundResponse>(`/api/recruitment/rounds/${id}/open`, { open });
}

export function deleteRound(id: number): Promise<void> {
  return api.delete<void>(`/api/recruitment/rounds/${id}`);
}

// ---------- Đơn ứng tuyển ----------

export type ApplicationFilters = {
  departmentId?: number;
  status?: ApplicationStatus;
};

// Bỏ trống = không lọc → không đưa lên URL
function filterQuery({ departmentId, status }: ApplicationFilters): string {
  const params = new URLSearchParams();
  if (departmentId !== undefined) params.set("departmentId", String(departmentId));
  if (status !== undefined) params.set("status", status);
  const query = params.toString();
  return query ? `?${query}` : "";
}

export function fetchApplications(roundId: number, filters: ApplicationFilters): Promise<ApplicationSummaryResponse[]> {
  return api.get<ApplicationSummaryResponse[]>(`/api/recruitment/rounds/${roundId}/applications${filterQuery(filters)}`);
}

export function exportApplications(roundId: number, filters: ApplicationFilters): Promise<void> {
  return downloadFile(`/api/recruitment/rounds/${roundId}/applications/export${filterQuery(filters)}`, "ung-vien.csv");
}

export function fetchApplication(id: number): Promise<ApplicationResponse> {
  return api.get<ApplicationResponse>(`/api/recruitment/applications/${id}`);
}

export function changeApplicationStatus(id: number, request: ApplicationStatusRequest): Promise<ApplicationResponse> {
  return api.patch<ApplicationResponse>(`/api/recruitment/applications/${id}/status`, request);
}
