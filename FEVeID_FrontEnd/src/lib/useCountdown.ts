import { useEffect, useState } from "react";

// Số giây còn lại tới mốc `iso` (Instant từ backend), tự giảm mỗi giây; 0 = đã hết giờ.
// Mỗi lần tính lại từ Date.now() chứ không "trừ 1" mỗi giây: tab bị trình duyệt cho ngủ (điện thoại chuyển sang
// app ngân hàng) thì setInterval chạy chậm/dừng, quay lại vẫn ra đúng số giây
export function useCountdown(iso: string | undefined): number {
  const [now, setNow] = useState(() => Date.now());

  useEffect(() => {
    if (!iso) return;
    const timer = setInterval(() => setNow(Date.now()), 1_000);
    return () => clearInterval(timer); // ≈ @PreDestroy: component biến mất thì tắt đồng hồ
  }, [iso]);

  if (!iso) return 0;
  return Math.max(0, Math.ceil((new Date(iso).getTime() - now) / 1_000));
}

// 754 → "12:34"
export function formatMmSs(seconds: number): string {
  const mm = Math.floor(seconds / 60);
  const ss = seconds % 60;
  return `${String(mm).padStart(2, "0")}:${String(ss).padStart(2, "0")}`;
}
