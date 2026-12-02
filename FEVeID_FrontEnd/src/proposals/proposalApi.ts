import { api } from "../api/client";
import type {
  ProposalDecisionRequest,
  ProposalFilter,
  ProposalRequest,
  ProposalResponse,
  ProposalSummaryResponse,
} from "../api/types";

// Mỗi hàm = một endpoint của ProposalController

// ---------- Người đề xuất (mọi thành viên) ----------

export function fetchMyProposals(): Promise<ProposalSummaryResponse[]> {
  return api.get<ProposalSummaryResponse[]>("/api/proposals/mine");
}

export function fetchProposal(id: number): Promise<ProposalResponse> {
  return api.get<ProposalResponse>(`/api/proposals/${id}`);
}

export function createProposal(request: ProposalRequest): Promise<ProposalResponse> {
  return api.post<ProposalResponse>("/api/proposals", request);
}

export function updateProposal(id: number, request: ProposalRequest): Promise<ProposalResponse> {
  return api.put<ProposalResponse>(`/api/proposals/${id}`, request);
}

export function submitProposal(id: number): Promise<ProposalResponse> {
  return api.post<ProposalResponse>(`/api/proposals/${id}/submit`);
}

export function deleteProposal(id: number): Promise<void> {
  return api.delete<void>(`/api/proposals/${id}`);
}

// ---------- BCN ----------

export function fetchProposalsForReview(filter: ProposalFilter): Promise<ProposalSummaryResponse[]> {
  return api.get<ProposalSummaryResponse[]>(`/api/proposals?filter=${filter}`);
}

export function claimProposal(id: number): Promise<ProposalResponse> {
  return api.post<ProposalResponse>(`/api/proposals/${id}/claim`);
}

export function decideProposal(id: number, request: ProposalDecisionRequest): Promise<ProposalResponse> {
  return api.post<ProposalResponse>(`/api/proposals/${id}/decision`, request);
}
