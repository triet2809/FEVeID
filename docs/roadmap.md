# Lộ trình phát triển

Nguyên tắc: làm theo lát dọc (migration → entity → API → test → màn hình) cho từng tính năng; mỗi giai đoạn phải ra được thứ CLB dùng thật được.

## Giai đoạn 0 – Nền móng (đang làm)

### Đã xong
- [x] Monorepo + git + GitHub, `.gitignore`, gỡ file IDE khỏi git
- [x] JWT secret chuyển sang biến môi trường `JWT_SECRET`
- [x] FR chuyển sang `docs/requirements.md`, `CLAUDE.md`

### Lỗi trong code hiện tại cần sửa (phát hiện 09/10/2026)
- [x] **Account DISABLED/LOCKED vẫn login được** – `auth/service/impl/UserDetailsServiceImpl.java` trả `new User(email, hash, authorities)` nên enabled/nonLocked luôn true. JWT filter cũng không kiểm tra lại trạng thái.
- [x] **Thiếu phân quyền** – `AccountController`: mọi user đã đăng nhập đều tạo được tài khoản (`POST /api/accounts/register`) và xem toàn bộ tài khoản. Cần `@EnableMethodSecurity` + `@PreAuthorize("hasRole('HR')")`; `GET /{id}` chỉ cho chính chủ hoặc HR/BCN.
- [x] **Exception handler** – `GlobalExceptionHandler` bắt mọi `RuntimeException` → 400 kèm `ex.getMessage()`: sai mật khẩu phải là 401, không tìm thấy là 404, trùng email là 409, lỗi lạ là 500 với message chung (không lộ chi tiết). Tạo exception riêng (`NotFoundException`, `ConflictException`, …).
- [ ] **HR đặt mật khẩu cho member** – nên gửi link đặt mật khẩu qua email, hoặc bắt đổi mật khẩu ở lần đăng nhập đầu. (30/11: member đã tự đổi được mật khẩu ở trang Hồ sơ, #68/#70; chưa bắt buộc đổi ở lần đầu, chưa có link qua email.)
- [x] Dọn dẹp: import thừa `AbstractPersistable_.id` trong `AccountController`; `email` dài 50 ở entity nhưng 255 ở DB; package `comon` → `common`; `SecurityConfig` chuyển ra package config chung.

### Mô hình dữ liệu nền
- [x] Tách `accounts` (đăng nhập) và `members` (hồ sơ CLB, member_status: CTV/ACTIVE/INACTIVE/DISQUALIFIED)
- [x] `departments` + `department_memberships(member, department, position, start_date, end_date)` – Department Leader là chức vụ trong ban
- [x] `terms` (kỳ học Fall/Spring/Summer, gian hàng đổi quà mở/đóng thủ công, kỳ hiện tại theo `Clock`)
- [x] Module upload file dùng chung (`common/upload`: `ImageValidator` + `ImageStorage`/Cloudinary)
- [x] Test tích hợp với Testcontainers
- [x] Khởi tạo frontend React (login + layout theo role; JWT trong cookie httpOnly + CSRF)

## Giai đoạn 1 – Sự kiện miễn phí trọn vòng
CRUD sự kiện, trang sự kiện công khai, đăng ký (nội bộ + khách), check-in QR, Finalize sự kiện (HR chốt tổ chức/hỗ trợ), sổ cái điểm.

## Sau MVP – Landing page khu công khai
Giới thiệu CLB, các ban, sự kiện nổi bật, tuyển CTV, gian hàng quà; nhiều hình ảnh + hiệu ứng khi cuộn (Motion). Khu nội bộ giữ Ant Design gọn.

- [x] Khung landing React + Motion theo bố cục Spectrum; header/footer chung cho các trang công khai, CSS Modules riêng (03/12, nhánh `feat/landing-page`).
- [ ] Chủ dự án bổ sung số liệu, thành tích, cảm nhận, liên hệ và ảnh CLB có quyền sử dụng trong `landingContent.ts` + `public/landing/` trước khi công bố.

## Giai đoạn 2 – Shop & tổng kết kỳ
Shop đổi quà, phát quà ở buổi tổng kết, Personal Journey, Dashboard cơ bản, thông báo trong app + email.

- [x] Shop đổi quà: quà theo kỳ, đổi/hủy (hoàn điểm), HR trao quà + xuất CSV, mở/đóng gian hàng, giao diện member + HR (Bài 15, PR #74–#77)
- [x] Bảng xếp hạng điểm theo kỳ / trọn đời (Bài 15.6)
- [x] Personal Journey: lịch sử ban, vai trò/trạng thái, sự kiện đã tham gia, timeline (Bài 16; danh hiệu chờ Awards)
- [x] Dashboard cơ bản: của tôi / ban (Trưởng, Phó ban) / toàn CLB (HR, BCN) từ dữ liệu đã có (Bài 17.1; số liệu tuyển CTV, Ticket, Event Proposal, danh hiệu thêm khi có module)
- [x] Thông báo trong app + email (Bài 17.2–17.5: backend #84, tự phát + email #85, giao diện chuông + hộp thư + trang đăng thông báo ở nhánh `feat/notification-ui`)

## Giai đoạn 3 – Sự kiện có phí
VietQR + webhook biến động số dư (SePay/Casso/PayOS – cần kiểm tra điều kiện), giữ chỗ có hạn, đối soát thủ công.

Chốt 01/12: SePay, giữ chỗ 15 phút, tiền đến sau khi hết hạn → đối soát thủ công (Bài 18).

- [x] Giá vé + đăng ký có phí → PENDING_PAYMENT + thông tin QR chuyển khoản (Bài 18.1, #89)
- [x] Webhook SePay: xác thực, chống trùng, khớp mã + số tiền → CONFIRMED (Bài 18.2, #90)
- [x] Job hết hạn giữ chỗ → EXPIRED (Bài 18.3, #91)
- [x] Danh sách đối soát cho HR + email xác nhận (Bài 18.4, #92)
- [x] Giao diện: ô giá vé, màn hình QR + đếm ngược (Bài 18.5, #93)

## Giai đoạn 4 – Event Proposal + tuyển CTV (chốt 03/12)
Phạm vi chi tiết và các câu cần hỏi: `docs/handoff.md`, mục "Kế hoạch Bài 19 + 20".

- [x] Event Proposal: member nộp đề xuất, BCN duyệt / từ chối / yêu cầu sửa, duyệt → tạo Event nháp (Bài 19, #95, 03/12)
- [x] Tuyển CTV đợt đầu: HR tạo đợt tuyển, form ứng tuyển công khai cho khách, HR xem/lọc/đổi trạng thái đơn, xuất CSV, Trưởng/Phó ban xem đơn vào ban mình (Bài 20, #97, 03/12)
- [x] Trang "Các ban": BCN tạo/sửa ban, HR gán/chuyển/rút thành viên + đổi chức vụ (nhánh `feat/department-management`, 03/12)
- [ ] Tuyển CTV phần sau: duyệt ứng viên → tạo tài khoản CTV + gán ban, email kết quả

Không làm: Awards / danh hiệu (chốt 03/12). Để sau, làm khi cần: Ticket.

## Giai đoạn 5+
Tính năng riêng của Department Leader, thống kê nâng cao, CMS thông tin CLB (giai đoạn đầu hardcode ở frontend).

## Ghi chú thiết kế đã thống nhất
- Trạng thái sự kiện nên chỉ lưu các bước do người quyết định (`DRAFT`, `PUBLISHED`, `COMPLETED`, `FINALIZED`, `CANCELLED`); "đang mở đăng ký / sắp diễn ra / đang diễn ra" suy ra từ thời gian. (Khác với FR mục 5.2 – cần chốt khi làm module Event.)
- Đổi quà: khóa dòng member (`SELECT ... FOR UPDATE`) chống tiêu điểm hai lần + khóa dòng reward rồi đếm lượt RESERVED/DELIVERED chống vượt số lượng (không lưu cột "còn lại"). Đã làm ở Bài 15.
- Giới hạn số lượng đăng ký: `UPDATE ... WHERE registered < capacity` (atomic).
- Check-in member: QR xoay vòng (HMAC theo khung thời gian ~30s); khách: vé QR cá nhân qua email; luôn có điểm danh thủ công dự phòng.
- Chia sẻ link sự kiện lên Facebook: backend có endpoint trả thẻ Open Graph rồi redirect sang trang React.
