import { api } from "../api/client";
import type { JourneyResponse } from "../api/types";

// Mỗi hàm = một endpoint của JourneyController bên backend

export function fetchMyJourney(): Promise<JourneyResponse> {
  return api.get<JourneyResponse>("/api/journey/me");
}

// Chỉ HR/BCN
export function fetchMemberJourney(memberId: number): Promise<JourneyResponse> {
  return api.get<JourneyResponse>(`/api/members/${memberId}/journey`);
}
