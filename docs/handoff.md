# Bàn giao giữa các phiên làm việc

File này dành cho Claude (và chính mình) khi chuyển máy hoặc mở phiên mới. Chủ dự án làm việc trên 2 máy: **laptop Windows** (ở công ty) và **Mac mini M4** (ở nhà). Bộ nhớ của Claude chỉ nằm trên từng máy, nên **mọi thứ cần nhớ giữa các phiên phải nằm trong file này**.

## Quy trình đầu phiên / cuối phiên

**Đầu phiên** (Claude tự làm, chỉ đọc):
1. `git fetch --all --prune`
2. `git branch -r --sort=-committerdate | head -5`: nhánh có commit mới nhất thường là việc đang làm dở.
3. Đọc mục **Trạng thái hiện tại** bên dưới **trên nhánh đó** (`git show origin/<nhánh>:docs/handoff.md`), vì bản trên `master` có thể cũ hơn.
4. So với `git status` của máy hiện tại; nếu nhánh local lệch remote thì báo người dùng trước khi làm tiếp.

**Cuối phiên** (trước khi rời máy):
1. Claude cập nhật mục **Trạng thái hiện tại** (đang ở bài nào, bước nào, việc dở dang, bước tiếp theo).
2. Commit cả việc dở dang lên nhánh đang làm (được phép dùng commit `chore: wip ...`; squash merge sẽ gộp lại sau) rồi `git push`.
3. Không để thay đổi chỉ nằm ở local, nếu không máy kia sẽ không thấy.

## Cách làm việc (mentor mode)

Chủ dự án là sinh viên năm 3, đây là dự án thật đầu tiên. Mục tiêu là **học bằng cách tự làm**, Claude hướng dẫn chứ không làm thay.

- Trả lời bằng **tiếng Việt**.
- Mỗi lần giao một khối việc vừa đủ lớn: vì sao cần làm, làm gì, lệnh để kiểm tra, các lỗi hay gặp.
- **Boilerplate** (entity, DTO, repository, migration theo mẫu có sẵn): đưa code mẫu luôn để tự gõ và hiểu.
- **Phần đáng học** (logic nghiệp vụ, test, chỗ dễ sai): đưa khung + TODO + gợi ý trước; nếu kẹt khoảng 15 phút thì đưa code mẫu.
- Trước khi chạy test: yêu cầu **đoán trước** kết quả (xanh/đỏ, status code); sau đó giải thích kết quả thật.
- Claude **không sửa code/config của dự án** trừ khi được nhờ cụ thể. Sửa docs, chạy lệnh chỉ đọc để chẩn đoán thì được.
- Luôn **kiểm tra trạng thái git/GitHub thật** trước khi coi một bước là xong.
- **Từ Bài 9 (chốt 23/11/2026), chia việc theo độ mới:**
  1. *Mẫu đã quen* (CRUD, DTO, migration, repository, trang danh sách/form giống trang đã làm): Claude viết code trên nhánh; chủ dự án đọc theo "bản đồ luồng" (bước nào chạy ở file:dòng nào) và trả lời 2–3 câu hỏi kiểm tra hiểu trước khi merge.
  2. *Kiến thức mới* (VietQR + webhook, QR check-in HMAC, job hết hạn giữ chỗ, upload ảnh): học trước (giải thích + sơ đồ + thử nhỏ trong playground) → viết test trước → chủ dự án tự viết phần lõi (20–60 dòng quyết định), Claude viết phần khung.
  3. *Tiền / bảo mật*: như loại 2, thêm: chủ dự án giải thích được từng dòng lõi; test các ca gửi trùng, gửi giả, gửi đồng thời.
  - Quy tắc chung: không merge code mà chủ dự án không giải thích được. Khi giải thích luồng frontend, dùng ngôn ngữ đơn giản và so sánh với Spring (Route ≈ @GetMapping, useParams ≈ @PathVariable, RequireAuth ≈ Security filter, TanStack Query ≈ @Cacheable); tránh dồn nhiều thuật ngữ một lúc.
- Hướng dẫn git: đưa cả thao tác Sourcetree lẫn lệnh git; nói rõ lệnh chạy trong shell nào.
- **PR description không ghi tên Claude** (không có dòng "Generated with Claude Code"), chốt 27/11/2026.
- Từ Bài 13 (27/11): chủ dự án nhờ Claude làm trọn bài (kể cả phần lõi "tiền"); luật "không merge code chưa giải thích được" vẫn giữ → cuối bài Claude đưa bản đồ luồng + câu hỏi về phần lõi.

### Quy trình Git / PR
- `master` được bảo vệ (ruleset "protect master"): chỉ merge qua PR, **squash only**, bắt buộc check CI `build` xanh. Không push thẳng lên `master`.
- Mỗi PR một thay đổi. Tạo nhánh mới từ `origin/master` mới nhất (không tạo từ nhánh đã squash merge).
- PR `fix/...`, `feat/...`: Claude review trước khi merge. PR `refactor/...`, `docs/...`, `chore/...`: tự merge khi CI xanh.
- Sau squash merge: sửa tiêu đề squash cho đúng nội dung, xóa nhánh (`git branch -D`), cập nhật master local.

## Lộ trình bài học

| Bài | Nội dung | Trạng thái |
|---|---|---|
| 1 | Docker Compose cho Postgres local | ✅ |
| 2 | Testcontainers | ✅ |
| 3 | GitHub Actions CI | ✅ |
| 4 | Branch protection | ✅ |
| 5 | Sửa lỗi nền móng theo hướng test-first (5.1 login DISABLED/LOCKED, 5.2 exception handler, 5.3 phân quyền, 5.4 dọn dẹp) | ✅ PR #4, #5, #7, #8, #9 |
| 6 | Tách `accounts` / `members` (6.1 entity, 6.2 tạo Member khi HR tạo account, 6.3 API hồ sơ + HR đổi trạng thái) | ✅ PR #12, #13, #15, #18, #20 |
| 7 | `departments` + `department_memberships` (7.1 CRUD ban, 7.2 gán/chuyển ban + chức vụ, 7.3 phân quyền Trưởng ban) | ✅ PR #22, #23, #24 |
| 8 | `terms` (8.1 CRUD + mở/đóng gian hàng, 8.2 kỳ hiện tại + `Clock` + lọc gian hàng đang mở) | ✅ PR #25, #26 |
| 8.5 | Học nhanh TypeScript + React (A: TS; B1–B4: component, state, useEffect, cập nhật dữ liệu; C1: React Router; C2: TanStack Query; C3: Ant Design) | ✅ 23/11 (playground ngoài repo) |
| 9 | Khởi tạo React (9.1 role trong `/me`, 9.2 JWT trong cookie httpOnly + CSRF, 9.3 khung `FEVeID_FrontEnd` + CI frontend, 9.4 login + layout/menu theo role) | ✅ PR #30, #31, #32, #33 |
| 10 | CRUD sự kiện + upload ảnh (10.1 tính trạng thái, 10.2 CRUD + lịch giai đoạn, 10.3a kiểm tra ảnh, 10.3b Cloudinary, 10.4 trang quản lý sự kiện) | ✅ PR #36, #37, #38, #40, #41 |
| 11 | Trang sự kiện công khai + đăng ký (11.1 API công khai, 11.2 member đăng ký + khóa chỗ, 11.3 khách đăng ký, 11.4 danh sách đăng ký, 11.5 frontend) | ✅ PR #43, #45, #46, #47, #48 |
| 12 | Check-in + sổ cái điểm (12.1 sổ cái, 12.2 QR xoay vòng HMAC, 12.3 check-in tay; 12.4 vé QR khách dời sau MVP; 12.5 NO_SHOW chuyển sang Bài 13) | ✅ PR #50, #51, #54, #55 |
| 13 | Finalize sự kiện (13.1 team sự kiện, lịch kỳ cố định, 13.2–13.4 chốt sự kiện backend + giao diện) | ✅ PR #57, #58, #60 |
| 14 | Deploy, mốc MVP (14.1 Dockerfile backend, 14.2 backend trong compose, 14.3 image frontend, 14.4 `compose.prod.yaml` + tài khoản HR đầu tiên, 14.5 tên miền + Cloudflare Tunnel (đổi từ "chuẩn bị VPS" ngày 30/11), 14.6 deploy trên Mac mini + backup; 14.7 lấp lỗ hổng MVP: đổi mật khẩu, trang Thành viên, tạo tài khoản theo role, đổi vai trò) | 🚧 14.1–14.4 xong (PR #61, #62, #63/#64); 14.5 xong phần Cloudflare + compose (#65); 14.7 xong (#68–#71, #72 chờ merge); 14.6 chờ VNNIC cấp phát tên miền |
| 14b | Landing page khu công khai + hiệu ứng (Motion), theo thiết kế chủ dự án tự làm (trước đây đánh số 14.5, đổi tên để khỏi trùng bước 14.5 chuẩn bị VPS) | |
| 15 | Shop đổi quà (15.1 bảng + quản lý quà + xem gian hàng, 15.2 học tranh chấp + test trước, 15.3 lõi đổi/hủy, 15.4 HR danh sách đăng ký + trao quà + CSV, 15.5 frontend, 15.6 bảng xếp hạng) | ✅ PR #74, #75, #76, #77; 15.6 nhánh `feat/points-leaderboard` |
| 16 | Personal Journey (16.1 lịch sử vai trò/trạng thái, 16.2 API Journey + timeline, 16.3 trang Hành trình) | ✅ 16.1 (#79), 16.2 (#81), 16.3 nhánh `feat/journey-page` |
| 17 | Dashboard, Thông báo | |
| 18 | VietQR | |
| 19–22 | Event Proposal, tuyển CTV, Awards, Ticket | |

Lịch dự kiến (khoảng 6h/ngày; đầu mỗi tuần xem lại tốc độ): tuần 1 (1–7/11) xong Bài 5–7 · tuần 2 Bài 8 + React cơ bản + Bài 9 · tuần 3 Bài 10–12 · tuần 4 Bài 13–14 → MVP khoảng **28/11/2026** · tháng 12 Bài 15–22.

Xem lại tốc độ ngày 09/11: tuần 1 mới xong Bài 5 và khoảng 70% Bài 6 (chậm khoảng 1,5 bài). Kế hoạch mới: tuần 2 xong Bài 6 + Bài 7, tuần 3 Bài 8 + React; MVP có thể lùi về khoảng 1–2/12.

Ngày 11/11: xong Bài 6, bắt đầu Bài 7, đúng kế hoạch mới.

Ngày 19/11: xong Bài 7 và Bài 8, đúng kế hoạch mới (tuần 3 = Bài 8 + React).

Ngày 23/11: xong 8.5 (TS/React, lâu hơn dự kiến vì chủ dự án hoàn toàn mới với frontend). Bài 9 bắt đầu tuần 4 (24/11); MVP (Bài 14) dự kiến lùi về khoảng 5–8/12.

Ngày 24/11: xong Bài 9 (gồm cả việc đổi sang cookie httpOnly, ngoài kế hoạch). Đúng kế hoạch mới: MVP khoảng 5–8/12.

Ngày 25/11 (rạng sáng): xong Bài 10, nhanh hơn kế hoạch nhờ Claude viết cả 10.3b + 10.4. Còn Bài 11–14 tới MVP.

Ngày 25/11 (tối): xong Bài 11 trong 1 ngày (Claude viết phần lớn, chủ dự án gõ lõi 11.2 theo code mẫu). Nhanh hơn kế hoạch: MVP có thể sớm hơn 5–8/12.

Ngày 27/11: xong Bài 12 (26–27/11) và Bài 13 (Claude làm trọn theo yêu cầu). Còn Bài 14 (Deploy) là tới MVP, sớm hơn kế hoạch 28/11–8/12.

Ngày 30/11: code MVP đủ dùng thật (thêm 14.7 lấp lỗ hổng). Deploy chỉ còn chờ tên miền; bắt đầu Bài 15 song song, sớm hơn kế hoạch "tháng 12 Bài 15–22".

## Trạng thái hiện tại

_Cập nhật: 2026-12-01 (trên laptop Windows)_

- **Tóm tắt nhanh:** MVP đã đủ code (#68–#72 đã merge). 14.6 (deploy) vẫn chờ VNNIC cấp phát tên miền `fpteventclub.id.vn`. **Bài 15 – Shop xong** (#74–#78). **Bài 16 – Personal Journey xong** (16.1 #79, 16.2 #81, 16.3 trên nhánh `feat/journey-page`). Tiếp theo: Bài 17 (Dashboard + Thông báo). Tên miền sẵn sàng thì dừng để làm 14.6 (các bước ở mục Bài 14 bên dưới).
- **Bài 16 – Personal Journey (01/12, requirements 2.3):**
  - Nguồn dữ liệu: ngày gia nhập `members.joined_at`; lịch sử ban + chức vụ trong ban có sẵn ở `department_memberships` (`assign()` đóng dòng cũ bằng `end_date` rồi thêm dòng mới); sự kiện đã tham gia = dòng ORGANIZE/SUPPORT/ATTEND trong sổ cái (chỉ sự kiện **đã chốt**, có sẵn vai trò + điểm); danh hiệu chờ Bài 21; vai trò CLB + trạng thái thành viên **bị ghi đè** (`setRole`, `setMemberStatus`) → cần bảng mới.
  - Quyết định đã chốt: không backfill (chưa deploy thật); ai xem: bản thân + HR/BCN (Trưởng ban để sau); danh hiệu hiện "Chưa có".
  - **16.1 (nhánh `feat/member-history`, Claude viết):** V17 `member_changes` (type ROLE/STATUS, `from_value` null = giá trị ban đầu lúc tạo tài khoản, `to_value`, `changed_by_member_id` null = hệ thống, chỉ thêm: entity `@Immutable` + trigger chặn UPDATE/DELETE như V12). `member/service/MemberHistory` (`recordCreated` / `recordRole` / `recordStatus`) gọi trong cùng transaction tại 5 chỗ: `AccountServiceImpl.createAccount` (thêm tham số `actorEmail`), `MemberServiceImpl.changeStatus` (thêm `actorEmail`) và `changeRole`, `BootstrapHrAccount`, `DevDataSeeder`. Đổi thất bại (409) hoặc gửi lại đúng vai trò cũ → không ghi dòng nào. 6 test `MemberChangeTest` + 1 kiểm tra trong `BootstrapHrAccountTest`, cả bộ 474 test xanh. Không đổi DTO nên không sinh lại `schema.d.ts`.
  - 16.1 merge ở #79. 2 câu kiểm tra (vì sao ghi lịch sử trong cùng transaction; gửi lại đúng vai trò cũ không ghi dòng nào) Claude trả lời theo yêu cầu.
  - **16.2 (#81):** module `journey/`: `JourneyServiceImpl` (Claude) gom 4 nguồn bằng 4 câu SELECT (`findByMemberIdOrderByStartDateAscIdAsc`, `MemberChangeRepository`, sổ cái `PointTransactionType.EVENT` kèm `event.phases` để lấy giờ kết thúc giai đoạn COMPLETED), DTO `JourneyResponse` (record lồng đặt tên OpenAPI `JourneyDepartmentStint`/`JourneyChange`/`JourneyEvent`/`JourneyTimelineItem`), `TimelineItem` có factory. **Lõi `JourneyTimeline.build` là hàm thuần** → `JourneyTimelineTest` là JUnit thường, không Spring/Docker. Chủ dự án xin code mẫu ngay (lần thứ 3 liên tiếp), gõ lại → 8/8 xanh; 3 câu kiểm tra (bỏ `if endDate` → NPE khi sort, UTC lệch ngày lúc nửa đêm, đổi thứ tự enum) Claude trả lời theo yêu cầu. **Lỗi tìm ra khi bấm thử 16.3:** "vào rồi rời cùng một ban trong một ngày" hiện "rời" trước "vào" vì đặc tả của Claude cho `DEPARTMENT_LEFT` luôn đứng trước `DEPARTMENT_JOINED`. Sửa (commit `fix:` trên #81): `TimelineKind.sameDayRank` (vào/rời ban chung hạng 3), duyệt các lần ở ban theo thứ tự thời gian thật (startDate, cùng ngày thì lần đã kết thúc trước), `List.sort` ổn định giữ thứ tự đó; thêm 2 test, cả bộ 489 xanh.
  - **16.3 (nhánh `feat/journey-page`, Claude viết):** module `src/journey/` (`journeyApi`, `journeyQueries` với `JOURNEY_KEY` — `staleTime` 5 phút nên `useChangeMemberStatus`, `useChangeMemberRole`, `useFinalizeEvent` invalidate thêm `["journey"]`; `journeyLabels.tsx` `describeTimelineItem` ghép câu + màu + icon, `POSITION_LABELS`; `JourneyView` dùng chung: thẻ tóm tắt + Tabs Dòng thời gian (antd 6 `Timeline` dùng `title`/`content`/`icon`, `reverse` + công tắc "Mới nhất trước") / Các ban / Sự kiện / Danh hiệu "Chưa có"). Trang `/app/journey` (menu "Hành trình của tôi") và `/app/members/:id/journey` (HR/BCN, mở bằng cách bấm tên ở trang Thành viên). `lib/time.ts` thêm `formatDate` cho LocalDate. Đã bấm thử trên bộ chạy tạm. Gotcha khi nạp dữ liệu thử bằng SQL: `psql -c` nhiều câu = 1 transaction (một câu lỗi là rollback hết), sequence không quay lại khi rollback (id nhảy), `events.check_in_secret` là `bytea` NOT NULL.
- **Bài 15 – Shop đổi quà (30/11):**
  - **15.1 (#74, Claude viết):** V15 `rewards` (`quantity` tổng, **không lưu "còn lại"**: còn lại = quantity − số lượt RESERVED/DELIVERED, tính lúc đọc), `redemptions` (1 lượt = 1 món), `point_transactions.redemption_id` + CHECK (REDEEM/REFUND ⇔ có redemption_id) + unique `(redemption_id, type)` (không bao giờ hoàn 2 lần). API HR/BCN `GET/POST /api/terms/{termId}/rewards`, `PUT /api/rewards/{id}` (khóa dòng reward, quantity < số đã đổi → 409), `PATCH .../visibility`, ảnh `PUT/DELETE .../image`. Member `GET /api/shop` (gian hàng đang mở, số dư **kỳ của gian hàng**, remaining, myCount). Q1–Q4 Claude trả lời theo yêu cầu; chủ dự án tự trả lời đúng câu kiểm tra "khóa member chặn âm điểm, khóa reward chặn đổi quá số lượng".
  - **15.2 (nhánh `feat/shop-redeem`, Claude viết khung + test):** V16 `redemptions.points_spent` (chụp giá lúc đổi; hủy hoàn đúng số đã trừ dù HR đổi giá sau). API `POST /api/rewards/{rewardId}/redemptions`, `POST /api/redemptions/{id}/cancel`, `GET /api/redemptions/me`; lịch sử điểm có `rewardName`. `RedemptionTest` 22 test (4 test đồng thời `race_*`). Claude đã kiểm chứng bằng bản giải riêng (không push): bản giải 22/22 xanh; bỏ 3 khóa → cả 4 `race_*` đỏ 3/3 lần (hủy 2 lần bị unique index V15 chặn → 500). Với khung TODO: 453 test, chỉ 21 test `RedemptionTest` đỏ → **CI của nhánh này đỏ cho tới khi viết xong lõi, đừng merge trước**.
  - Thiết kế đã chốt: `redeem` khóa member (`findByAccountEmail` lấy id → `findByIdForUpdate`) rồi reward; kiểm tra shop mở → hết quà → giới hạn mỗi người → số dư kỳ của món quà; ghi redemption + dòng REDEEM âm. `cancel` **chỉ khóa dòng redemption** (hủy chỉ làm số dư tăng / số đã đổi giảm nên không kiểm tra nào bị phá); lượt người khác → 404; member cần shop mở, HR/BCN hủy bất cứ lúc nào (`cancelledBy` = HR, điểm hoàn cho chủ lượt đổi). Món ẩn → 404.
  - Câu hỏi: Q5 chủ dự án trả lời "không có kiểm tra nào bị phá khi số giảm" (đúng ý); Q6 (thiếu khóa thì test đồng thời đỏ mọi lần hay thỉnh thoảng) — "không biết", Claude giải thích ở phiên 30/11.
  - **15.3 (PR #75):** chủ dự án gõ lõi `redeem()`/`cancel()` theo code mẫu Claude đưa (xin mẫu ngay, không thử trước). Lần đầu 10 test đỏ do viết `<=` thay vì `<` ở kiểm tra số dư (số dư vừa đủ bị chặn); chủ dự án tưởng là lỗi race vì 3 test `race_*` đỏ theo → bài học: tìm điểm chung của các test đỏ + đọc `expected/but was` (thiếu khóa thì ra 2 thành công, không phải 0). Sửa xong 22/22. 3 câu kiểm tra (2 lần find ở bước 1, `.member(actor)` khi HR hủy giúp, món ẩn trả 404): Claude trả lời theo yêu cầu.
  - **15.4 (nhánh `feat/shop-delivery`, Claude viết):** `RedemptionManagementController` (HR/BCN): `GET /api/terms/{termId}/redemptions?status=` (gom theo món, trong món theo tên), `POST /api/redemptions/{id}/deliver` (khóa dòng redemption như hủy → trao vs hủy cùng lúc chỉ 1 bên thắng; bỏ khóa thì test `race_deliverVsCancel` đỏ 3/3; không cần shop mở), `GET /api/terms/{termId}/redemptions/export` (CSV UTF-8 có **BOM** cho Excel, CRLF, chỉ RESERVED + DELIVERED, mọi ô bọc `"..."`, ô bắt đầu `= + - @` thêm `'` chống **CSV injection**; không khai báo `produces` để lỗi 404 vẫn trả JSON). `RedemptionResponse` thêm `memberId`, `memberName`, `deliveredByName`. 11 test `RedemptionManagementTest`, cả bộ 463 test xanh.
  - **15.5 (nhánh `feat/shop-frontend`, Claude viết):** module `src/shop/` (`shopApi`, `shopQueries` với `useShopMutation` làm mới cả cụm khóa `shop`/`redemptions`/`rewards`/`points` sau mọi thao tác, `shopLabels`, `RewardCard`, `MyRedemptionsTable`, `RewardFormModal`, `RewardTable`, `TermRedemptionTable`). Trang `/app/shop` (mọi người: gian hàng đang mở theo kỳ + số dư kỳ đó, nút khóa sẵn kèm lý do: hết quà / đã đổi tối đa / thiếu điểm; "Quà của tôi" có nút Hủy khi shop còn mở) và `/app/shop-admin?term=` (HR/BCN, `ROLE_GROUPS.shopManagers`: chọn kỳ, công tắc mở/đóng shop có hỏi lại, tab Phần quà: thêm/sửa/ẩn/ảnh; tab Đăng ký nhận quà: lọc trạng thái, Đã trao, Hủy giúp, Xuất CSV qua `downloadFile` mới trong `api/client.ts`). Lịch sử điểm hiện `rewardName`. Backend: `ShopResponse.Item` đặt tên OpenAPI `ShopRewardItem`. Claude bấm thử thật trên trình duyệt (Postgres 5544 + backend 8091 + Vite 5174, đã dọn): đổi → số dư/còn lại/myCount cập nhật; hủy → hoàn điểm; HR sửa số lượng, trao quà, CSV có BOM và bỏ lượt hủy; console sạch. Lỗi tìm được khi thử: antd ép con trực tiếp của `Card cover` thành `display:block` → bọc `<div>`. Gotcha môi trường: backend chạy bằng `mvnw spring-boot:run` trên Windows cần `-Dspring-boot.run.jvmArguments=-Duser.timezone=Asia/Ho_Chi_Minh` (JVM mặc định `Asia/Saigon`, Postgres 17 từ chối); tab trình duyệt chạy nền làm hiệu ứng Popconfirm/Modal của antd đứng ở khung đầu → bấm nút trong Popconfirm qua DOM.
  - 15.5 merge ở #77. Câu hỏi kiểm tra 15.4 (deliver không cần shop mở, BOM) chủ dự án tự trả lời, lẫn "khóa dòng" với quy tắc nghiệp vụ "shop còn mở" → Claude giải thích; 2 câu 15.5 (409 khi món cuối vừa bị đổi, vì sao invalidate `["points"]`) Claude trả lời theo yêu cầu.
  - **15.6 (nhánh `feat/points-leaderboard`, Claude viết):** `GET /api/points/leaderboard?termId=` (HR/BCN; bỏ trống = trọn đời): một câu GROUP BY trên sổ cái, **bỏ REDEEM/REFUND** (đổi quà không làm tụt hạng), `HAVING SUM > 0`, cùng điểm cùng hạng kiểu thi đấu (10, 10, 8 → 1, 1, 3) tính trong `PointServiceImpl.getLeaderboard`. 5 test `LeaderboardTest` (có REDEEM thật qua `shopService.redeem`), cả bộ 468 test xanh. Trang `/app/leaderboard?term=` / `?scope=lifetime` (menu "Bảng xếp hạng", `memberManagers`): mặc định kỳ chứa hôm nay, top 3 có tag màu, bấm tên → `/app/member-points?member=`. Đã bấm thử trên bộ chạy tạm. Gotcha: worktree mượn `node_modules` bằng junction thì `tsc -b` dùng chung `tsbuildinfo` trong `node_modules/.tmp` của thư mục chính → build có thể bỏ qua kiểm tra kiểu; chạy `npx tsc -p tsconfig.app.json --noEmit --incremental false` để chắc.
  - Còn có thể làm thêm cho Shop (không chặn): member xem bảng xếp hạng (FR chỉ ghi HR/BCN), khiếu nại điểm (11.3, thuộc Ticket – Bài 22).
- **Lấp lỗ hổng MVP (30/11, Claude làm theo yêu cầu, chủ dự án merge):**
  - **#68** `PUT /api/accounts/me/password` (đổi mật khẩu của chính mình): body `{currentPassword, newPassword}`, mật khẩu mới 8–72 ký tự (BCrypt chỉ dùng 72 byte đầu và ném lỗi nếu dài hơn), sai mật khẩu hiện tại → **400 chứ không phải 401** (frontend coi 401 là hết phiên và đá về `/login`), trùng mật khẩu cũ → 400, CSRF bắt buộc khi dùng cookie. Lõi `AccountServiceImpl.changePassword` dùng `passwordEncoder.matches` (không `encode(x).equals(hash)` vì BCrypt có salt ngẫu nhiên). 6 test `ChangePasswordTest`. Giới hạn đã biết: phiên JWT trên máy khác vẫn dùng được tới khi hết hạn; `@Size(max=72)` đếm ký tự, mật khẩu toàn chữ có dấu có thể vượt 72 byte → 500 (hiếm).
  - **#69** trang `/app/members` (thay `PlaceholderPage`): module mới `src/members/` (`memberApi`, `memberQueries` với khóa `["members"]` dùng chung cho mọi ô chọn người, `memberLabels` có `ALLOWED_TRANSITIONS` chép từ `MemberStatus.canTransitionTo` + `normalizeForSearch` tìm không dấu, `CreateAccountModal`), `pages/members/MemberListPage.tsx`. `useMembers` chuyển từ `events/` sang `members/`. HR: tạo tài khoản (mật khẩu ngẫu nhiên bằng `crypto.getRandomValues`, bước 2 hiện email + mật khẩu để chép, không xem lại được), đổi trạng thái (hỏi lại khi "Đã loại"), không tự đổi của mình; BCN chỉ xem.
  - **#70** form đổi mật khẩu ở trang Hồ sơ (`auth/ChangePasswordForm.tsx`, ô "nhập lại" chỉ kiểm tra ở trình duyệt).
  - **#71** `CreateAccountRequest.role` (không gửi = MEMBER, mặc định đặt trong compact constructor của record); chỉ HR gọi được nên chỉ HR tạo được HR/PRESIDENT. Sửa luôn mật khẩu tạo tài khoản max 100 → 72 (73+ ký tự từng ra 500). Form tạo tài khoản có ô Vai trò + cảnh báo khi chọn HR/BCN.
  - **#72 (đang mở, chờ chủ dự án merge)** `PATCH /api/members/{id}/role` — HR đổi vai trò (bầu BCN mới mỗi năm): không tự đổi của mình (409), không đổi cho người đã bị loại (409), gỡ quyền HR thì `AccountRepository.findActiveByRoleForUpdate(HR)` khóa mọi dòng HR rồi mới đếm → CLB luôn còn ≥ 1 HR kể cả khi 2 HR gỡ quyền nhau cùng lúc (đã thử bỏ khóa: test đồng thời đỏ 3/3). Có hiệu lực ngay ở request kế tiếp vì `JwtAuthenticationFilter` gọi `loadUserByUsername` (đọc role từ DB) mỗi request. 12 test `MemberRoleTest`. Frontend: nút "Đổi vai trò" (luôn hỏi lại), màn hình "Đã tạo tài khoản" hiện role **từ response** (không từ form), bảng thành viên `scroll x: "max-content"`.
  - Claude tự thử mọi PR trên Postgres tạm (cổng 5544) + backend tạm (8091, vì 8081 bị container `nexus-user-service` chiếm) + Vite tạm (5174, file `vite.claude.config.ts` tạm, `node_modules` mượn bằng junction `mklink /J` rồi gỡ bằng `rmdir`), làm trong git worktree ở scratchpad để không đụng thư mục của chủ dự án. Sinh `schema.d.ts` bằng `npx openapi-typescript http://localhost:8091/v3/api-docs`.
- **Bài học 30/11 (rạng sáng):**
  - Chủ dự án báo "tạo BCN nhưng đăng nhập vẫn là thành viên": backend IntelliJ bật lúc 03:02, chuyển nhánh lúc 03:26 → backend chạy code cũ, Vite thì tự nạp frontend mới; Jackson mặc định **bỏ qua trường JSON lạ không báo lỗi** nên `role` bị lờ đi. → **Đổi nhánh / `git pull` có code backend thì phải Stop + Run lại backend.** Kiểm tra bằng thời điểm khởi động process (`Get-Process -Id <pid>`, cột StartTime) so với `git reflog --date=iso`.
  - Màn hình kết quả hiện dữ liệu từ form thay vì từ response sẽ che lỗi → hiện cái backend thật sự đã lưu.
  - antd `Modal.afterOpenChange` chỉ chạy **sau khi hiệu ứng mở xong**; tab chạy nền có thể không chạy hiệu ứng → đừng điền dữ liệu bắt buộc ở đó (dùng `initialValues`). Ảnh chụp màn hình trong lúc hiệu ứng chưa xong có thể không thấy modal dù DOM vẫn mở.
  - #68, #69, #70, #71 đều được merge khi câu hỏi kiểm tra chưa trả lời (xem "Câu hỏi kiểm tra còn treo (30/11)").

- **Đang làm Bài 14 – Deploy. Quyết định 30/11: deploy MVP trên Mac mini ở nhà + Cloudflare Tunnel** (thay cho thuê VPS). Lý do: 0đ (điện ~10–25k/tháng: M4 rảnh ~5 W, cả bộ app ~6–10 W), Tunnel là kết nối *từ Mac đi ra* nên không cần IP công khai, không mở cổng router (chạy được sau CGNAT), Cloudflare lo HTTPS. Đổi lại: Mac phải bật 24/7, mất điện/mạng ở nhà là web sập. Muốn chuyển sang VPS thì bỏ `-f compose.tunnel.yaml` là về đúng phương án Caddy tự HTTPS (các bước VPS giữ ở bullet "Phương án VPS" bên dưới). Đã cân nhắc và loại: Oracle Always Free (máy ít tải bị thu hồi, cần thẻ quốc tế, hay hết capacity), Hetzner Singapore (tăng giá mạnh 2026), VPS Việt Nam 2 GB khoảng 130–210k/tháng (vẫn là lựa chọn tốt nếu Mac không ổn; khi thuê phải chọn **KVM**, không chọn OpenVZ/LXC vì Docker không chạy).
  - **Đã xong (30/11):**
    - Tên miền **`fpteventclub.id.vn`** (miễn phí cho 18–23 tuổi, đăng ký ở iNET qua edu.inet.vn + eKYC, đứng tên cá nhân chủ dự án). **Đang ở trạng thái "Đang chờ cấp phát"** → iNET chặn đổi nameserver (lỗi "Trạng thái đối tượng cập nhật bị cấm"); `Resolve-DnsName fpteventclub.id.vn -Type NS -Server a.dns-servers.vn` vẫn báo không tồn tại (kiểm tra lúc 2h sáng 30/11).
    - Cloudflare (tài khoản "FEVeID"): đã thêm zone `fpteventclub.id.vn` gói Free (chưa có bản ghi DNS nào, đang Pending vì chưa đổi nameserver); đã kích hoạt Zero Trust Free (Cloudflare bắt buộc lưu phương thức thanh toán, $0, không dùng Access/Gateway nên không bị tính user). Đã tạo Tunnel **`feveid`** (Networking → Tunnels) + route `fpteventclub.id.vn` → `http://web:80`. Token tunnel chủ dự án tự giữ (không nằm trong repo/chat); lộ thì bấm **Rotate token**.
    - PR #65: `compose.prod.yaml` thêm `x-logging: &default-logging` (json-file 10m × 3) cho cả 3 service; file mới **`compose.tunnel.yaml`** (override): `web` đặt `SITE_ADDRESS: ":80"` + `ports: !reset []` (Caddy chỉ HTTP trong mạng Docker), service `cloudflared` (`cloudflare/cloudflared:2026.10.7`, `tunnel --no-autoupdate run`, `TUNNEL_TOKEN` từ `.env`). Claude đã chạy `config` xác nhận `web` không còn cổng và bỏ `!reset` thì cổng 80/443 vẫn còn (Compose nối list chứ không thay).
    - #65 bị merge **trước khi Claude review** và còn sót 4 dấu `← MỚI` + thiếu newline cuối `compose.tunnel.yaml` → đã sửa ở #66. Tiêu đề squash #61, #63, #65 bị để nguyên kiểu "Feat/..." → nhắc sửa ô tiêu đề khi bấm Squash and merge.
  - **Bước tiếp theo:**
    0. Merge **#72** (sau khi trả lời 2 câu hỏi của nó). Trên máy đang chạy backend: `git pull` rồi **Stop + Run lại backend**.
    1. Chờ tên miền sang "Đang hoạt động" ở iNET (nếu lâu: kiểm tra bản khai/email xác nhận; hoặc gọi iNET 1900 9250 nhờ gỡ cờ cấm cập nhật). Rồi iNET → Tên miền → ba chấm → **Cập nhật DNS** → **bỏ tích "Tự động bật OneShield"** → thay bằng 2 nameserver Cloudflare (`*.ns.cloudflare.com`, lấy ở trang tên miền trên Cloudflare) → kiểm tra bằng lệnh `Resolve-DnsName` ở trên. Nếu iNET có bật DNSSEC thì tắt trước.
    2. Cloudflare báo **Active** → bật **SSL/TLS → Edge Certificates → Always Use HTTPS** (vào bằng `http://` thì cookie `Secure` không lưu → không đăng nhập được). Kiểm tra bản ghi CNAME của tunnel đã được tự tạo ở DNS (không thêm bản ghi A tay).
    3. Trên Mac mini: System Settings → Energy: *Prevent automatic sleeping when the display is off*, *Wake for network access*, *Start up automatically after a power failure*; macOS update chỉ tải về, không tự cài. Docker Desktop: Resources → Memory **4 GB**, bật *Start Docker Desktop when you sign in*. Quyết định còn mở: bật tự đăng nhập (phải tắt FileVault) hay giữ FileVault và chấp nhận web sập sau mất điện tới khi đăng nhập lại — Claude nghiêng về giữ FileVault cho MVP.
    4. `git pull` → **`docker compose -f compose.prod.yaml down -v` đúng 1 lần** để xóa DB thử của 14.4 (HR mật khẩu thử) → **từ đây không bao giờ dùng `-v` nữa** (xóa DB thật).
    5. `.env` ở gốc repo với secret **mới**: `DB_PASSWORD`, `JWT_SECRET` (`openssl rand -base64 48`), `BOOTSTRAP_HR_EMAIL`, `BOOTSTRAP_HR_PASSWORD` (≥ 12 ký tự), `CLOUDINARY_URL` (key production riêng tên `FEVeID-prod`), `TUNNEL_TOKEN`. Không cần `SITE_ADDRESS` (override đặt `:80`).
    6. `docker compose -f compose.prod.yaml -f compose.tunnel.yaml up -d --build` → Cloudflare Tunnel chuyển **Healthy** → mở `https://fpteventclub.id.vn` → đăng nhập HR bootstrap → **đổi mật khẩu HR ngay ở trang Hồ sơ** → xóa `BOOTSTRAP_HR_*` khỏi `.env` → HR tạo tài khoản BCN (chọn vai trò Ban Chủ nhiệm) → cài backup `pg_dump` định kỳ (đẩy file ra ngoài Mac: Google Drive/iCloud). Kiểm tra `docker system df` (ước tính 5–8 GB).
    7. Song song trong lúc chờ tên miền: bắt đầu **Bài 15** (14.6 xen vào khi tên miền sẵn sàng).
  - **Lỗ hổng MVP còn lại (không chặn dùng thật):** trang Ban (`/api/departments` chỉ PRESIDENT tạo, gán ban `PUT /api/members/{memberId}/department` chỉ HR) và trang Kỳ (`/app/terms`) chưa có giao diện — BCN tạm tạo ban qua API; `/me` chưa có ban + chức vụ nên menu chưa có mục cho Trưởng/Phó ban; HR vẫn tự Disqualify được chính mình qua API (giao diện đã chặn).
  - **Gợi ý Bài 15 (Shop đổi quà, requirements mục 11):** `rewards` (quà theo kỳ, tồn kho) + `redemptions` (`RESERVED → DELIVERED`, + `CANCELLED`) + dòng REDEEM/REFUND trong sổ cái `point_transactions` (đã có sẵn loại này, tổng trọn đời không tính REDEEM/REFUND). Chỗ dễ sai: đổi quà phải **khóa dòng member khi tính số dư** + trừ tồn kho atomic (`UPDATE ... WHERE stock > 0`), chỉ đổi khi gian hàng kỳ đó `shop_open`; hủy thì hoàn điểm (REFUND) + trả tồn kho. Đây là loại "tiền" → theo cách làm: học trước + test trước (gửi trùng, đồng thời, tồn kho = 1 mà 2 người cùng đổi), chủ dự án giải thích được từng dòng lõi.
  - **Phương án VPS (dự phòng, soạn 29/11):** Ubuntu 24.04 LTS x86_64, ≥ 2 GB RAM, đặt ở Việt Nam hoặc Singapore. Laptop Windows **đã có SSH key** `~/.ssh/id_ed25519` (tạo 12/10); nhà cung cấp chỉ gửi mật khẩu root thì chép key bằng PowerShell `Get-Content $env:USERPROFILE\.ssh\id_ed25519.pub | ssh root@IP "mkdir -p ~/.ssh && chmod 700 ~/.ssh && cat >> ~/.ssh/authorized_keys && chmod 600 ~/.ssh/authorized_keys"`. VPS tính giờ (DigitalOcean/Vultr) để tập: **Power off vẫn bị tính tiền, phải Destroy**. Các bước: (1) `ssh-keygen -t ed25519` trên Mac (Mac **chưa có SSH key**), `pbcopy < ~/.ssh/id_ed25519.pub`; (2) tạo VPS, dán public key, không dùng mật khẩu; (3) bản ghi A `@` → IP, kiểm tra `dig +short`; (4) `ssh root@IP`, `apt update && apt upgrade -y`; (5) `adduser feveid` + `usermod -aG sudo` + `rsync --archive --chown=feveid:feveid ~/.ssh /home/feveid`, thử đăng nhập ở cửa sổ mới; (6) `/etc/ssh/sshd_config.d/99-feveid.conf`: `PermitRootLogin no`, `PasswordAuthentication no`, `systemctl restart ssh` — **luôn giữ 1 phiên SSH đang mở khi thử**; (7) `ufw allow OpenSSH`, `80,443/tcp`, `443/udp`, rồi `ufw enable`; (8) swap 2 GB (build Maven/Node trên VPS ngốn RAM); (9) cài Docker từ kho chính thức docs.docker.com + `usermod -aG docker feveid`, `docker run --rm hello-world`; (10) `unattended-upgrades`.
  - VPS — sau đó **14.6**: `git clone` (repo public, HTTPS) → tạo `.env` thật ở gốc repo (secret **mới**, không dùng lại giá trị thử) → `docker compose -f compose.prod.yaml up -d --build` → mở tên miền thật có HTTPS → đăng nhập HR bootstrap → xóa `BOOTSTRAP_HR_*` khỏi `.env` → cài backup DB (`pg_dump` định kỳ). Cần `CLOUDINARY_URL` production.
  - ✅ 14.3 `FEVeID_FrontEnd/Dockerfile` (node:24-alpine `npm ci` + `npm run build` → `caddy:2-alpine` + `dist/` vào `/srv`, image ~90 MB), `.dockerignore` (`node_modules/`, `dist/`), `Caddyfile`: `{$SITE_ADDRESS::80}` (mặc định HTTP cổng 80), `encode zstd gzip`, `handle /api/*` → `reverse_proxy backend:8080`, còn lại `try_files {path} /index.html` + `file_server`, `/assets/*` cache `immutable`. Service `web` trong `FEVeID_BackEnd/compose.yaml` (profile `app`, cổng `8088:80`). **Quyết định 28/11: dùng Caddy thay nginx** (tự HTTPS); "frontend và `/api` chung domain" giữ nguyên.
  - ✅ 14.4a `common/config/BootstrapHrAccount` (`ApplicationRunner`, không có profile): đặt `BOOTSTRAP_HR_EMAIL` + DB chưa có tài khoản nào → tạo 1 HR (+ Member "HR"); DB đã có tài khoản → bỏ qua (idempotent); mật khẩu < 12 ký tự → `IllegalStateException`. Tài khoản đầu phải là HR vì chỉ HR tạo được tài khoản. 4 test `BootstrapHrAccountTest`, cả bộ 383 test xanh.
  - ✅ 14.4b `compose.prod.yaml` ở **gốc repo** (`name: feveid`): chỉ `web` mở 80/443 (+443/udp), postgres/backend không có `ports:`, `restart: unless-stopped`, backend `mem_limit: 1g`, volume `pgdata` + `caddy_data` (chứng chỉ) + `caddy_config`. `.env` ở **gốc repo** (đã trong `.gitignore`) vừa điền `${DB_PASSWORD}`/`${SITE_ADDRESS}` vừa là `env_file` cho backend: `DB_PASSWORD`, `JWT_SECRET`, `BOOTSTRAP_HR_EMAIL`, `BOOTSTRAP_HR_PASSWORD`, `SITE_ADDRESS`, `CLOUDINARY_URL`. Đã chạy thử trên Mac với `SITE_ADDRESS=localhost`: HTTP → 308 → HTTPS, log "Bootstrap HR: đã tạo tài khoản", `docker ps` chỉ web có `0.0.0.0:...`. Mac có `.env` thử nghiệm ở gốc repo; tắt bộ thử bằng `docker compose -f compose.prod.yaml down -v`.
  - ✅ 14.1 `FEVeID_BackEnd/Dockerfile`: multi-stage (JDK + `mvnw package -DskipTests` → JRE), user `feveid` không có shell (`useradd --system --no-create-home`), `ENTRYPOINT` dạng mảng với `-Duser.timezone=Asia/Ho_Chi_Minh -XX:MaxRAMPercentage=75`. `.dockerignore` loại `target/`, `.env`, `.idea/`. Đã đổi tên `DockerFile` → `Dockerfile` bằng `git mv` (Linux phân biệt hoa thường).
  - ✅ 14.2 `compose.yaml`: thêm `healthcheck` (`pg_isready`) cho postgres + service `backend` (`build: .`, `env_file: .env`, `SPRING_DATASOURCE_URL=jdbc:postgresql://postgres:5432/FEVeID`, `depends_on: condition: service_healthy`, `profiles: ["app"]`). `docker compose up -d` vẫn chỉ bật Postgres như cũ; chạy cả backend: `docker compose --profile app up --build` (tắt app trong IntelliJ trước vì cùng cổng 8080). Chủ dự án đã chạy thành công.
- **Quyết định đã chốt 28/11:** deploy MVP lên **VPS riêng** (tối thiểu 2 GB RAM, Ubuntu 24.04 LTS) — **ngày 30/11 đổi sang Mac mini + Cloudflare Tunnel** (xem đầu mục); các điểm dưới đây vẫn đúng cho cả hai cách. Những điểm phải xử lý khi deploy:
  - Bắt buộc có **tên miền + HTTPS**: cookie `access_token` là `Secure` (`JWT_COOKIE_SECURE` mặc định `true`) → chạy `http://IP` thì không đăng nhập được.
  - `DevDataSeeder` chỉ chạy với profile `dev` → production không có tài khoản HR nào; cần cách tạo tài khoản đầu tiên (làm ở 14.4).
  - Docker mở cổng vượt qua `ufw` → `compose.prod.yaml` chỉ để service web công khai mở 80/443, Postgres và backend **không** có `ports:`.
  - Mac build ra image arm64, VPS thường là x86_64 → lúc đầu build ngay trên VPS (`git pull` + `docker compose up --build`); sau MVP mới chuyển sang GitHub Actions build image.
  - Việc chủ dự án chuẩn bị song song: chọn nhà cung cấp VPS, hỏi CLB đã có tên miền chưa, lấy `CLOUDINARY_URL` cho production.
- **Câu hỏi kiểm tra Bài 14 còn treo:** (1) `git mv` file vừa sửa thì `git status` hiện `R` hay `D` + `A`; (2) trong compose mà để `SPRING_DATASOURCE_URL` là `localhost:5433` thì lỗi gì; (3) lần build lại sau khi `dependency:go-offline` bị huỷ thì nhanh hay chậm hơn, vì sao; (4) bỏ `try_files` thì F5 ở `/app/events` ra gì, vì sao `npm run dev` không gặp; (5) tháo khối `count() > 0` trong `BootstrapHrAccount` thì test nào đỏ; (6) vì sao kiểm tra mật khẩu đặt sau kiểm tra DB; (7) Safari đăng nhập được ở `https://localhost` không, vì sao ở `http://localhost:8088` có thể không; (8) sau khi khóa SSH thì `ssh root@IP` ra sao; (9) bỏ `!reset`, chỉ để `ports: []` trong `compose.tunnel.yaml` thì `web` còn cổng 80/443 không, vì sao; (10) `cloudflared` không có `ports:` mà người ngoài vẫn vào được web, vì sao; (11) chạy `Resolve-DnsName` ngay sau khi đổi nameserver thì thấy nameserver của ai, vì sao. Đã có đáp án: `npm ci` được cache khi chỉ sửa code; image web không chứa `node_modules` (~90 MB); 308 = chuyển hẳn sang HTTPS; cổng `8080/tcp` không có `0.0.0.0:` = chỉ trong mạng Docker.
- **Câu hỏi kiểm tra còn treo (30/11):**
  - #68 (bảo mật): vì sao `encode(x).equals(hash)` luôn sai mà `matches` đúng; vì sao controller lấy email từ `authentication` chứ không nhận từ body; test CSRF chặn kiểu tấn công nào (kể kịch bản).
  - #69: tạo tài khoản xong ô chọn "Người phụ trách" ở trang Sự kiện tự thấy người mới, vì sao; ẩn nút với PRESIDENT có đủ chặn không, chặn thật ở đâu; vì sao mật khẩu ban đầu chỉ hiện một lần.
  - #70: vì sao ô "nhập lại mật khẩu" không gửi lên backend.
  - #71: vì sao mặc định MEMBER đặt trong compact constructor của record chứ không ở service; MEMBER sửa frontend gửi `"role": "PRESIDENT"` thì backend chặn ở đâu, mã gì.
  - #72 (quyền hạn, nên trả lời trước khi merge): vì sao khóa dòng HR rồi mới đếm, không khóa thì sao; vì sao token lấy trước khi đổi vai trò vẫn có quyền mới ngay.
- **Bài học 30/11 (laptop):** `git add` file rỗng rồi mới gõ nội dung → `AM`, bản chờ commit là file rỗng → `git add` lại trước khi commit; trên laptop chưa có `.env` ở gốc repo nên `docker compose -f compose.prod.yaml ... config` báo `env file ... not found` (tạo `.env` rỗng để kiểm tra rồi xóa); trong Service URL của Tunnel dùng `http://web:80`, không dùng `localhost` (trong container `cloudflared`, localhost là chính nó); giao diện Cloudflare mới không có nút Next khi tạo tunnel — token lấy bằng nút copy ở lệnh "Run tunnel with Docker", route thêm bằng **Add route**.
- **Bài học 29/11 (Mac mini):** file tạo trong IntelliJ mà chưa lưu → Docker báo `the Dockerfile cannot be empty` (manh mối: `transferring dockerfile: 31B`), kiểm tra bằng `wc -c`; tạo class bằng New → Java Class rồi dán code mẫu → trùng `package`/`class` + thừa `{}` (⌘A xóa hết trước khi dán, hoặc New → File); IntelliJ đang chạy app giữ cổng 8080 → `docker compose --profile app up` báo `address already in use` (chạy bằng Docker thì Stop app trong IntelliJ); lệnh `git`/`docker compose -f` báo không thấy file → kiểm tra đang đứng ở thư mục nào (dấu nhắc `FEVeID %` = gốc repo); nhánh tạo từ `origin/master` sẽ theo dõi `origin/master` → lần đầu dùng `git push -u origin <nhánh>`. Chủ dự án thích được giải thích bằng ví dụ đời thường (cơm hộp = image, nhà hàng/lễ tân = Caddy, chìa khóa dự phòng = bootstrap).
- **Bài học 28/11 (Mac mini):**
  - IntelliJ mở project ở **gốc repo** (`.idea` nằm ở `FEVeID/`) và Run Configuration `FeVeIdApplication` không đặt Working directory → app chạy từ `FEVeID/`, không thấy `FEVeID_BackEnd/.env` → `Could not resolve placeholder 'JWT_SECRET'`. Sửa: Edit Configurations → Working directory = `.../FEVeID/FEVeID_BackEnd`. Lý do: `spring.config.import=optional:file:.env[.properties]` là đường dẫn **tương đối với thư mục chạy**, và `optional:` bỏ qua im lặng khi không thấy file.
  - `docker run --env-file` và compose `env_file` đọc `.env` **nguyên văn**: `JWT_SECRET =` (có dấu cách) bị Docker từ chối, dấu cách đầu giá trị bị tính vào mật khẩu. Spring đọc kiểu `.properties` thì tự bỏ dấu cách nên trước đây không lộ lỗi. Luôn viết `TEN=giatri`.
  - `useradd` trên Ubuntu là `--no-create-home` (có gạch giữa). Lệnh trong `RUN` lỗi mà in ra cả bảng hướng dẫn → sai tên tuỳ chọn; xem bằng `docker run --rm <image> <lệnh> --help`.
  - YAML: thụt lề quyết định cấu trúc (`backend` thụt 4 dấu cách thành con của `postgres`); tên thuộc tính compose dùng gạch dưới (`container_name`). Kiểm tra bằng `docker compose config --quiet` trước khi chạy.
  - Đọc stack trace: dòng `Caused by:` **cuối cùng** là nguyên nhân gốc; `Process finished with exit code 0` trong IntelliJ không có nghĩa là app chạy được.
- **Quyết định đã chốt 27/11:**
  - Lịch kỳ cố định: Spring 01/01–30/04, Summer 01/05–31/08, Fall 01/09–31/12 (`TermSeason`). `POST /api/terms` nhận `{season, year}`, bỏ `PUT /api/terms/{id}`. `TermService.getOrCreateContaining(date)` tự tạo kỳ khi **ghi** điểm (`INSERT ... ON CONFLICT DO NOTHING`); chỗ chỉ đọc không tự tạo.
  - Điểm sự kiện vào kỳ chứa **ngày kết thúc sự kiện** (giờ VN), không phải kỳ lúc bấm chốt.
  - HR check-in tay được sau khi COMPLETED cho tới lúc chốt; member tự quét QR vẫn chỉ trong ONGOING.
  - Chốt 1 lần, không mở lại; phát sai thì sửa bằng dòng ADJUSTMENT.
  - Mức điểm `app.points.organize/support/attend` (4/2/1) trong `application.properties` (`PointRules`).
- **Bài 12 đã làm gì (để các bài sau dùng lại):**
  - `CheckInCodes`: mã = HMAC(secret của sự kiện, khung 30 giây), chấp nhận ±1 khung. V11: `events.check_in_secret`, `registrations.checked_in_at/checked_in_by_member_id`. Member chưa đăng ký mà có mặt (còn chỗ) → tạo đăng ký CHECKED_IN luôn (walk-in).
  - V12 `point_transactions`: append-only (trigger chặn UPDATE/DELETE, dọn test bằng TRUNCATE), unique `(event_id, member_id)` cho ORGANIZE/SUPPORT/ATTEND. Số dư kỳ = SUM theo kỳ; tổng trọn đời không tính REDEEM/REFUND. HR điều chỉnh tay khóa dòng member trước khi tính số dư.
  - Trang `/app/events/:id/check-in-screen` (QR xoay vòng), `/app/check-in` (member quét), `/app/points`, `/app/member-points`.
- **Bài 13 đã làm gì:**
  - V13 `event_staff` (mỗi người 1 vai trò ORGANIZER/SUPPORTER trong 1 sự kiện). `GET/PUT /api/events/{id}/staff`: PUT thay cả team, khóa dòng sự kiện, xóa bằng JPQL `@Modifying` (Hibernate flush INSERT trước DELETE nên `deleteAll(list)` đụng unique khi đổi vai trò).
  - V14 `events.finalized_at/finalized_by_member_id`. `GET /api/events/{id}/finalization` (xem trước / kết quả đọc từ sổ cái), `POST` chốt: khóa dòng sự kiện → chưa chốt + COMPLETED → kiểm tra team → kỳ của ngày kết thúc → ghi sổ cái (tổ chức > hỗ trợ > tham gia, khách không điểm) → khóa sự kiện → CONFIRMED thành NO_SHOW (bulk UPDATE). Sau khi chốt: không sửa team, không check-in tay.
  - Frontend: tab "Team" (`events/StaffSection.tsx`), tab "Chốt sự kiện"/"Kết quả chốt" (`events/FinalizationSection.tsx`), check-in bù trong tab Đăng ký.
  - Test: 379 test xanh; các test đồng thời (lưu team, tự tạo kỳ, chốt) đã thử bỏ khóa/ON CONFLICT để xác nhận chúng đỏ thật. Claude đã bấm thử toàn luồng trên DB riêng (Postgres container tạm cổng 5544, backend 8081, Vite 5174).
  - **Bài học CI 27/11:** CI Linux chạy class test theo thứ tự file system (Windows theo bảng chữ cái) → test cũ dọn DB bằng `deleteAll()` từng bảng xanh ở máy nhưng đỏ trên CI. Từ nay mọi test dọn DB bằng `DatabaseCleaner.clean(jdbcTemplate)` (TRUNCATE mọi bảng CASCADE). Thử ở máy: `./mvnw verify -Dsurefire.runOrder=reversealphabetical`.
- **Câu hỏi kiểm tra còn treo:**
  - 13.1 (trả lời 27/11): câu 1 (vì sao xóa bằng JPQL) chưa đúng, câu 2 (bỏ khóa thì sao) chưa biết, câu 3 (400 vs 404) nhầm với quy tắc 403/404 → Claude đã giải thích lại. Hỏi lại ngắn câu 2 khi review `feat/event-finalize`.
  - Lịch kỳ (#58): "findContaining rồi save() khi 2 HR cùng cộng điểm ngày 01/01 thì sao"; "vì sao màn xem điểm không được tự tạo kỳ" — chưa trả lời.
  - Chốt sự kiện: vì sao khóa dòng sự kiện; vì sao kỳ lấy theo ngày kết thúc; unique index V12 bảo vệ gì nếu code lỗi chạy 2 lần — chưa trả lời.
  - Từ Bài 11 vẫn treo (xem lịch sử git của file này nếu cần): câu hỏi frontend 11.5, chưa hiện "còn X chỗ", khách chưa hủy được đăng ký, chưa có wishlist.
- **Ghi chú kỹ thuật mới:**
  - Postgres 17 từ chối múi giờ JVM `Asia/Saigon` (mặc định của Windows) khi chạy backend ngoài IntelliJ → thêm `-Duser.timezone=Asia/Ho_Chi_Minh`.
  - antd 6.7: `List` đã lỗi thời (dùng `Listy` hoặc tự dựng bằng `Flex`).
  - Dự án chưa khai báo prettier trong `package.json` (format khi lưu dùng extension của editor).
- Cách Claude tự thử giao diện mà không đụng máy chủ dự án: Postgres container tạm riêng (image `postgres:17` có sẵn), backend tạm 8081 (profile dev, tài khoản HR test tự tạo, truyền mọi giá trị bằng tham số dòng lệnh vì `.env` bị chặn), Vite tạm 5174 proxy sang 8081; xong thì xóa container + config tạm. Trước khi thử upload thật thì đẩy sequence id sự kiện lên cao để không ghi đè ảnh dev thật trên Cloudinary.
- Bài học 25/11: chủ dự án đổi nhánh trong Sourcetree/IntelliJ ngay trên thư mục Claude đang làm → Claude luôn chạy `git branch --show-current` trước commit/push; việc song song dùng git worktree.

### Bài 10 đã làm gì (24–25/11)
- Backend `feveid/event/`: `events` + `event_phases` (V8). Trạng thái hiển thị tính lúc đọc: `EventStatusCalculator.compute(publication, phaseSlots, now)`; lịch kiểm tra bằng `PhaseScheduleValidator`. `/api/events` chỉ HR/PRESIDENT: CRUD, `PUT /{id}/phases` (thay cả lịch), `POST /{id}/phases/{phaseId}/start-now`, `publish`, `cancel` (vĩnh viễn), `DELETE` chỉ DRAFT. Sự kiện thuộc cả CLB, không có ban phụ trách; `owner` để trống được.
- Upload ảnh `common/upload/`: `ImageValidator` (magic bytes JPEG/PNG/WebP, ≤ 10MB) → `ImageStorage` (interface) → `CloudinaryImageStorage` (`cloudinary-http5` 2.6.0, `app.cloudinary.url=${CLOUDINARY_URL:}`, trống → 502). `PUT/DELETE /api/events/{id}/banner`, `public_id=feveid/events/{id}/banner` + `overwrite=true`. Test dùng `@MockitoBean ImageStorage`. Multipart 10MB → 413. Dùng lại cho avatar sau này.
- Frontend: `src/events/` (`eventApi`, `eventQueries` + `useEventMutation`, `eventLabels`, `EventInfoForm`, `PhaseSchedule` với `Form.List`, `BannerSection`), `src/pages/events/` (`/app/events`, `/new`, `/:id`), `src/lib/time.ts` (dayjs, hiển thị `Asia/Ho_Chi_Minh`), `api.upload` (FormData, không tự đặt Content-Type). Ảnh hiển thị qua `bannerThumb(url, width)` = `w_…,c_limit,f_auto,q_auto`.
- Cloudinary: cloud `uxnv0tiq`, API key "FEVeID". `CLOUDINARY_URL` trong `FEVeID_BackEnd/.env` từng máy (laptop có; **Mac mini chưa có**). Tài khoản mới dùng *dynamic folders* → ảnh nằm ở thư mục gốc Media Library, tìm bằng ô search (`feveid/events`); muốn hiện đúng thư mục thì thêm `asset_folder` khi upload (chưa làm).

### Bài 9 đã làm gì (23–24/11)
- **PR #30 – JWT trong cookie httpOnly** (chủ dự án chọn cookie thay vì localStorage):
  - `POST /api/auth/login` → `204` + `Set-Cookie: access_token` (`HttpOnly; Secure; SameSite=Strict; Path=/api; Max-Age` = hạn token), body rỗng; `POST /api/auth/logout` → cookie rỗng `Max-Age=0`. Tạo cookie ở `auth/security/AuthCookies`. `JwtAuthResponse` đã xóa.
  - `JwtAuthenticationFilter`: có header `Authorization` thì **chỉ** dùng header (không lùi về cookie), không có thì đọc cookie. Swagger/Postman/test vẫn dùng Bearer (test lấy token từ cookie trong `tokenOf()`).
  - CSRF: `csrf.spa()` (cookie `XSRF-TOKEN` đọc được bằng JS ↔ header `X-XSRF-TOKEN`), chỉ bắt khi request dùng cookie `access_token` làm danh tính: bỏ qua `/api/auth/login`, request có header `Authorization`, request không có cookie `access_token` (ẩn danh vẫn ra 401 chứ không phải 403). GET không bị kiểm tra → **không bao giờ viết endpoint GET sửa dữ liệu**.
  - `app.jwt.cookie-secure=${JWT_COOKIE_SECURE:true}`; `springdoc.swagger-ui.csrf.enabled=true`. Test `AuthCookieTest` (10 test: thuộc tính cookie, CSRF thiếu/sai/đúng, cookie giả, header sai không lùi về cookie, logout).
- **PR #31** – `GET /api/members/me` trả thêm `role`.
- **PR #32 – khung `FEVeID_FrontEnd`**: Vite 8 + React 19 + TS 6 + antd 6 + TanStack Query 5 + react-router 7 (cấu hình chép từ playground). `src/api/client.ts` là chỗ duy nhất gọi backend (`api.get/post/...`, `HttpError`, `credentials: "same-origin"`); chủ dự án tự viết `readCookie` + gắn header CSRF. Job CI `frontend-build` (`npm ci` → lint → `tsc -b` + `vite build`). `openapi-typescript` 7.13 chỉ khai báo hỗ trợ TS 5 → dùng `overrides` trong `package.json` (đã thử chạy được).
- **PR #33 – login + layout theo role**:
  - Frontend không giữ token nên "đã đăng nhập chưa" = kết quả `GET /api/members/me`, cache key `["me"]` (`auth/useMe.ts`; `useCurrentUser()` dùng bên trong `RequireAuth`).
  - `RequireAuth`: đang tải → Spin; 401 → `/login` kèm `state.from`; lỗi khác → `Result` lỗi. `RequireRole` + `ROLE_GROUPS` (`auth/roles.ts`) dùng chung cho menu (`layouts/AppLayout.tsx`) và route (`App.tsx`, khu nội bộ dưới `/app`).
  - `LoginPage`: login xong `invalidateQueries(["me"])` → `/me` 200 → `if (me.isSuccess) <Navigate>` (cũng chặn người đã đăng nhập vào `/login`). `useLogout`: gọi logout + `queryClient.clear()` + về `/login`. `main.tsx`: query nào 401 (trừ `/me`) → `resetQueries(["me"])` → về `/login`.
  - Backend: `MemberResponse` có `@Schema(requiredMode = REQUIRED)` cho field luôn có giá trị → kiểu TS không có `?`. `src/api/schema.d.ts` đã sinh và commit.
  - Claude đã thử trên trình duyệt (chưa đăng nhập → `/login`, validate form, sai mật khẩu → message backend); luồng đăng nhập thật do chủ dự án tự thử (đã thấy `document.cookie` chỉ có `XSRF-TOKEN`).
- **Quyết định đã chốt (23/11):** form dùng `Form` của antd (không React Hook Form/Zod); API client = `openapi-typescript` (chỉ sinh kiểu) + `fetch` tự viết; khi deploy frontend và `/api` **chung domain** (nginx phục vụ React + proxy `/api`) nên không cần CORS; test frontend (Playwright luồng login/logout) để sau MVP.
- Đã gỡ extension Codacy (VS Code) + `~/.codacy` + `.codacy/` trong playground (Codacy sinh file luật AI `.github/instructions/`).

### Còn treo
- **Thêm `frontend-build` vào required checks** của ruleset "protect master" (hiện chỉ bắt `build` backend → PR vẫn merge được khi CI frontend đỏ). Chủ dự án tự làm trên GitHub.
- **Quy tắc:** đổi DTO backend → chạy backend rồi `npm run gen:api` trong cùng PR (CI không phát hiện `schema.d.ts` cũ). DTO khác ngoài `MemberResponse` vẫn toàn field `?` → thêm `@Schema(requiredMode = REQUIRED)` khi frontend bắt đầu dùng.
- `/me` chưa có ban + chức vụ → menu chưa có mục cho Trưởng/Phó ban; làm khi có trang quản lý ban.
- JWT không thu hồi được khi logout (stateless; chỉ xóa cookie). Chấp nhận cho MVP.
- **Mac mini:** chưa thử frontend. Safari có thể không lưu cookie `Secure` trên `http://localhost` → nếu đăng nhập xong vẫn bị đá về `/login`, đặt `JWT_COOKIE_SECURE=false` trong `.env` (hoặc dùng Chrome).
- Màu chủ đạo `#7E00B2` (`src/theme.ts`) là tạm, đo từ ảnh áo CLB → hỏi người thiết kế lấy mã gốc.
- Buổi tổng kết kỳ có thể kiêm **kết nạp thành viên mới** (CTV → ACTIVE hàng loạt) → nhớ khi làm tuyển CTV.
- Từ trước: HR đặt mật khẩu cho member (`roadmap.md`); HR tự Disqualify chính mình/PRESIDENT; lịch sử đổi trạng thái thành viên; tìm kiếm + phân trang; khoảng trống giữa 2 kỳ đã giải quyết bằng lịch kỳ cố định (27/11).

### Ghi chú về cách học (cập nhật 25/11)
- Chủ dự án nói rõ: **backend đã rõ ("đúng nghề"), frontend còn mơ hồ nhiều.** Ngày 25/11 Claude đã giải thích lại cấu trúc `FEVeID_FrontEnd/src` theo bảng so sánh với Spring (`App.tsx` ≈ `@GetMapping`, `RequireAuth/RequireRole` ≈ security filter/`@PreAuthorize`, `*Queries.ts` ≈ service + `@Cacheable/@CacheEvict`, `*Api.ts` + `api/client.ts` ≈ Feign/RestTemplate + filter, `schema.d.ts` ≈ DTO, `*Labels.ts` ≈ enum → nhãn, `pages/` = màn hình theo URL, `layouts/` = khung + `<Outlet/>`), 5 khái niệm (component/props, hook `use…`, useQuery/useMutation/invalidate, Route/useParams/useSearchParams/Outlet, antd) và đi theo luồng bấm "Đăng ký tham gia" từ URL tới backend rồi vẽ lại. Ý chính cần nhắc lại: frontend không "ra lệnh sửa nút", chỉ làm mới dữ liệu → giao diện tự vẽ lại.
- Từ nay: backend giải thích ngắn, tập trung chỗ mới; **frontend** mỗi lần thêm trang thì kèm bản đồ luồng theo đúng mẫu trên + 1–2 câu "sửa ở đâu" (chỉ cần nêu tên file).

### Ghi chú về cách học (24/11)
- Bài 9 chủ dự án xin code mẫu cho phần frontend ("không rõ code FE") → với frontend, đưa code mẫu có comment so sánh Java ngay, rồi hỏi câu kiểm tra.
- Câu trả lời kiểm tra Bài 9: nhầm "trình duyệt tự gửi cookie" với "JS tự gắn header" (CSRF); tưởng GET thiếu CSRF → 401 (thật ra 200); tưởng quên `queryClient.clear()` thì "còn token, báo 401" (thật ra lộ dữ liệu người trước, không có lỗi gì). Đúng: thêm trang mới = route + trang + mục menu. Hay muốn bỏ qua câu hỏi kiểm tra ("tôi hiểu rồi, qua tiếp") → vẫn hỏi ngắn, ghi lại câu chưa trả lời.
- Vẫn chạy `npm` ở gốc repo (lần này `npm run dev` "không chạy được" vì đứng ở `D:\FEVeID`) → luôn nhắc `cd FEVeID_FrontEnd`, dấu nhắc phải là `PS D:\FEVeID\FEVeID_FrontEnd>`.
- Đã bật format khi lưu (commit `style: format LoginPage`).

### Bài học kỹ thuật cũ vẫn cần nhớ (17–19/11)
- `@PreAuthorize` gọi bean: tên `#...` phải trùng tên tham số Java; trả 403 (không phải 404) cho ban không tồn tại.
- Self-invocation không đi qua proxy → `@Transactional`/`@Cacheable` bị bỏ qua.
- `@NotBlank` chỉ cho `String`; `LocalDate` dùng `@NotNull`. Validation chéo: `@AssertTrue isXxx()` trả `true` khi field null. Field bắt buộc trong request dùng `Boolean` (không `boolean`).
- Git: tạo nhánh từ `origin/master` (không từ nhánh cũ); `AM` trong `git status` → `git add -A` trước khi commit; nhận review nhiều mục thì làm checklist.

## Cài đặt máy mới

Chung:
- JDK **25** (Temurin). IntelliJ: Project Structure → SDK → Download JDK → Temurin 25.
- Docker (Docker Desktop trên Mac, chạy được image arm64 của `postgres:17` và Testcontainers).
- Tạo `FEVeID_BackEnd/.env` từ `.env.example` (`DB_PASSWORD`, `JWT_SECRET`). **Không commit file này.** Giá trị `DB_PASSWORD` phải khớp giữa `.env` (compose dùng) và Run Configuration của IntelliJ.
- Postgres: `docker compose up -d` trong `FEVeID_BackEnd/`, map cổng **5433** (`application.properties` trỏ tới `localhost:5433`).
- Run Configuration của app: **Working directory = thư mục `FEVeID_BackEnd`** (Spring tự đọc `.env` qua `spring.config.import=optional:file:.env[.properties]`, đường dẫn tương đối với thư mục chạy; sai thư mục thì báo thiếu `JWT_SECRET`). Profile dev: `SPRING_PROFILES_ACTIVE=dev` + `DEV_HR_EMAIL`, `DEV_HR_PASSWORD`; VM option `-Duser.timezone=Asia/Ho_Chi_Minh`. `.env` viết dạng `TEN=giatri`, không có dấu cách quanh `=` (Docker đọc nguyên văn).
- Test: `./mvnw test` (Testcontainers tự bật Postgres; cần Docker đang chạy).
- Frontend: Node **24** + npm. Trong `FEVeID_FrontEnd/`: `npm install` (lần đầu), `npm run dev` → http://localhost:5173 (cần backend ở 8080). Không chạy npm ở gốc repo.

Riêng laptop Windows:
- `JAVA_HOME` hệ thống là JDK 21, `java` trên PATH là 1.8 → `./mvnw` ở terminal báo "release version 25 not supported" nếu không đặt `JAVA_HOME` sang JDK 25 (`C:\Users\Admin\.jdks\temurin-25.0.3`). Chạy test trong IntelliJ thì không bị.
- Terminal mặc định là PowerShell (không có `openssl`); nút Terminal của Sourcetree mở Git Bash.
- Postgres 17 cài trên Windows chiếm cổng 5432, nên mới dùng 5433.
- TZ mặc định của JVM là `Asia/Saigon`, image Postgres trên Debian 13 không nhận → luôn đặt `-Duser.timezone=Asia/Ho_Chi_Minh` (surefire đã đặt sẵn cho test).
- Chưa cài `gh`; kiểm tra GitHub qua `curl https://api.github.com/repos/triet2809/FEVeID/...` (repo public).
- Chạy Maven ở PowerShell: đứng trong `FEVeID_BackEnd/` rồi `$env:JAVA_HOME="C:\Users\Admin\.jdks\temurin-25.0.3"; .\mvnw.cmd test` (đứng ở gốc repo sẽ báo `./mvnw not recognized`).
- Docker Desktop hay tự tắt (đã gặp 3 lần ngày 06–07/11) → test lỗi `Previous attempts to find a Docker environment failed`. Chạy `docker ps` trước khi test; nên bật Settings → General → *Start Docker Desktop when you sign in*. Máy còn có các container `nexus-*` của dự án khác chiếm cổng 5432.
- `node`/`npm` trên PATH lấy từ `D:\OpenClawAI\node.exe` (v24.16).
- IntelliJ IDEA Ultimate 2026.2: có JPA Buddy (Ctrl+Shift+A → "Entities from DB"), plugin EnvFile đã cài.

Riêng Mac mini:
- Có sẵn `openssl` để tạo `JWT_SECRET`: `openssl rand -base64 48`.
- Nếu `./mvnw` báo không có quyền chạy: `chmod +x mvnw` (file đã có mode 100755 trong git).
- Đã setup: Temurin 25 (arm64, là `java` mặc định), Docker Desktop, `.env` (đã bỏ dấu cách quanh `=` ngày 28/11; chưa có `CLOUDINARY_URL`), container `feveid-postgres` (volume `feveid_backend_feveid-pgdata`, đã chạy đủ migration V1–V14), image `feveid-backend`, Sourcetree, `gh` (đã đăng nhập, protocol https). IntelliJ đã cần đặt Working directory (xem phần Chung). **Chưa kiểm tra Node** (frontend cần v24: `node -v`).
- Repo ở `/Users/mac/FEVeID/FEVeID`. `./mvnw` và `docker compose` phải chạy trong `FEVeID_BackEnd/`; lệnh git chạy ở đâu trong repo cũng được.
- Máy **không có SSH key** → remote `origin` phải dùng HTTPS (`https://github.com/triet2809/FEVeID.git`). Nếu Sourcetree/git báo `Permission denied (publickey)` thì remote đang là `ssh://...`: đổi lại sang HTTPS.
