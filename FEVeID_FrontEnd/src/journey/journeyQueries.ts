import { useQuery } from "@tanstack/react-query";
import { fetchMemberJourney, fetchMyJourney } from "./journeyApi";

// ["journey", "me"] và ["journey", 12] cùng bắt đầu bằng "journey".
// Journey ghép từ nhiều nơi (trạng thái, vai trò, ban, điểm sự kiện), mà QueryClient giữ cache 5 phút (main.tsx),
// nên các thao tác làm đổi những thứ đó phải invalidate JOURNEY_KEY: đổi trạng thái/vai trò (memberQueries),
// chốt sự kiện (eventQueries). Giống @CacheEvict ở mọi service ghi dữ liệu mà cache này phụ thuộc
export const JOURNEY_KEY = ["journey"] as const;

export function useMyJourney() {
  return useQuery({ queryKey: [...JOURNEY_KEY, "me"], queryFn: fetchMyJourney });
}

export function useMemberJourney(memberId: number) {
  return useQuery({
    queryKey: [...JOURNEY_KEY, memberId],
    queryFn: () => fetchMemberJourney(memberId),
  });
}
