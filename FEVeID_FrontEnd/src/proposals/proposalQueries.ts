import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { App } from "antd";
import { errorMessage } from "../api/client";
import type { ProposalFilter, ProposalResponse } from "../api/types";
import { EVENTS_KEY } from "../events/eventQueries";
import { fetchMyProposals, fetchProposal, fetchProposalsForReview } from "./proposalApi";

// ["proposals", "mine"] · ["proposals", "review", filter] · ["proposals", 12].
// Mọi thao tác đổi một đề xuất đều làm danh sách cũ → invalidate cả cụm ["proposals"]
export const PROPOSALS_KEY = ["proposals"] as const;
export const proposalKey = (id: number) => ["proposals", id] as const;

export function useMyProposals() {
  return useQuery({ queryKey: [...PROPOSALS_KEY, "mine"], queryFn: fetchMyProposals });
}

// Đề xuất do người khác gửi tới bất cứ lúc nào → staleTime 0: mở trang / quay lại tab là hỏi lại
export function useProposalsForReview(filter: ProposalFilter) {
  return useQuery({
    queryKey: [...PROPOSALS_KEY, "review", filter],
    queryFn: () => fetchProposalsForReview(filter),
    staleTime: 0,
  });
}

export function useProposal(id: number) {
  return useQuery({ queryKey: proposalKey(id), queryFn: () => fetchProposal(id) });
}

// Lưu / gửi / nhận duyệt / quyết định đều trả về ProposalResponse mới (cùng cách useEventMutation):
// ghi thẳng vào cache chi tiết + đánh dấu các danh sách cũ + báo xanh; lỗi thì hiện message của backend.
// successMessage là hàm khi câu chữ phụ thuộc kết quả (vd Duyệt / Từ chối)
export function useProposalMutation<TVariables>(
  mutationFn: (variables: TVariables) => Promise<ProposalResponse>,
  successMessage: string | ((saved: ProposalResponse) => string),
) {
  const queryClient = useQueryClient();
  const { message } = App.useApp();

  return useMutation({
    mutationFn,
    onSuccess: (saved) => {
      queryClient.setQueryData(proposalKey(saved.id), saved);
      queryClient.invalidateQueries({
        queryKey: PROPOSALS_KEY,
        // Bỏ qua bản chi tiết vừa ghi: khóa ["proposals", id] cũng bắt đầu bằng "proposals"
        predicate: (query) => query.queryKey[1] !== saved.id,
      });
      if (saved.eventId) {
        queryClient.invalidateQueries({ queryKey: EVENTS_KEY, exact: true }); // duyệt → có bản nháp sự kiện mới
      }
      message.success(typeof successMessage === "function" ? successMessage(saved) : successMessage);
    },
    // vd 409 "đã có người nhận duyệt" (BCN khác vừa bấm): làm mới để thấy trạng thái thật
    onError: (err) => {
      queryClient.invalidateQueries({ queryKey: PROPOSALS_KEY });
      message.error(errorMessage(err));
    },
  });
}
