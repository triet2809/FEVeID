import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { App } from "antd";
import { errorMessage } from "../api/client";
import { JOURNEY_KEY } from "../journey/journeyQueries";
import { fetchDepartment, fetchDepartmentMembers, fetchDepartmentOverview } from "./departmentApi";

// ["departments"] (danh sách tên ban, dùng ở nhiều nơi: useDepartments) · ["departments", "overview"] ·
// ["departments", 3] · ["departments", 3, "members"]. Sửa gì cũng invalidate cả cụm ["departments"]
export const DEPARTMENTS_KEY = ["departments"] as const;

export function useDepartmentOverview() {
  return useQuery({ queryKey: [...DEPARTMENTS_KEY, "overview"], queryFn: fetchDepartmentOverview });
}

export function useDepartment(id: number) {
  return useQuery({ queryKey: [...DEPARTMENTS_KEY, id], queryFn: () => fetchDepartment(id) });
}

export function useDepartmentMembers(id: number) {
  return useQuery({ queryKey: [...DEPARTMENTS_KEY, id, "members"], queryFn: () => fetchDepartmentMembers(id) });
}

// Tạo/sửa ban, gán/chuyển/rút thành viên. Đổi ban/chức vụ còn làm đổi Hành trình (lịch sử ban) và dashboard
// (ban của tôi, số người mỗi ban) → làm mới cả hai. Lỗi hiện message của backend (vd 409 "Ban này đã có trưởng ban")
export function useDepartmentMutation<TVariables, TResult>(
  mutationFn: (variables: TVariables) => Promise<TResult>,
  successMessage: string,
) {
  const queryClient = useQueryClient();
  const { message } = App.useApp();
  return useMutation({
    mutationFn,
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: DEPARTMENTS_KEY });
      queryClient.invalidateQueries({ queryKey: JOURNEY_KEY });
      queryClient.invalidateQueries({ queryKey: ["dashboard"] });
      message.success(successMessage);
    },
    onError: (err) => {
      queryClient.invalidateQueries({ queryKey: DEPARTMENTS_KEY });
      message.error(errorMessage(err));
    },
  });
}
