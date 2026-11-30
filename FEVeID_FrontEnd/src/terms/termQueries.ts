import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { App } from "antd";
import { api, errorMessage } from "../api/client";
import type { TermResponse } from "../api/types";

// GET /api/terms (TermController): mọi kỳ, mới nhất trước. Trang "Kỳ học" sau này dùng lại
export function fetchTerms(): Promise<TermResponse[]> {
  return api.get<TermResponse[]>("/api/terms");
}

// PATCH /api/terms/{id}/shop (HR/BCN): mở/đóng gian hàng đổi quà của kỳ
export function changeShopStatus(termId: number, open: boolean): Promise<TermResponse> {
  return api.patch<TermResponse>(`/api/terms/${termId}/shop`, { open });
}

export const TERMS_KEY = ["terms"] as const;

export function useTerms() {
  return useQuery({ queryKey: TERMS_KEY, queryFn: fetchTerms });
}

// Mở/đóng gian hàng: danh sách kỳ (shopOpen) + gian hàng member thấy (["shop"]) đều đổi
export function useChangeShopStatus() {
  const queryClient = useQueryClient();
  const { message } = App.useApp();

  return useMutation({
    mutationFn: ({ termId, open }: { termId: number; open: boolean }) => changeShopStatus(termId, open),
    onSuccess: (term) => {
      queryClient.invalidateQueries({ queryKey: TERMS_KEY });
      queryClient.invalidateQueries({ queryKey: ["shop"] });
      message.success(term.shopOpen ? `Đã mở gian hàng ${term.name}` : `Đã đóng gian hàng ${term.name}`);
    },
    onError: (err) => message.error(errorMessage(err)),
  });
}
