// Tiền đồng (backend trả số nguyên, đơn vị đồng): 1500000 → "1.500.000 đ"
export function formatVnd(amount: number): string {
  return `${amount.toLocaleString("vi-VN")} đ`;
}
