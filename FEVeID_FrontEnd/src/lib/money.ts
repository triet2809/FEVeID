// Tiền đồng (backend trả số nguyên, đơn vị đồng): 1500000 → "1.500.000 đ"
export function formatVnd(amount: number): string {
  return `${amount.toLocaleString("vi-VN")} đ`;
}

// Giá vé sự kiện: 0 = miễn phí (events.price, Bài 18)
export function formatPrice(price: number): string {
  return price > 0 ? formatVnd(price) : "Miễn phí";
}
