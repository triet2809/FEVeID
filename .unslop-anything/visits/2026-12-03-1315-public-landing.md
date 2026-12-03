# Chẩn đoán và xử lý giao diện công khai FEVeID

Verdict: Khung tạm đã có hành trình rõ ràng; ảnh và câu chuyện thật của CLB vẫn là phần cần chủ dự án bổ sung.

Stack: React 19, TypeScript, Vite, React Router, TanStack Query, Ant Design ở khu nội bộ; Motion và CSS Modules ở landing.

Reviewed: `/`, khung `/events`, `/events/:id`, `/recruitment`; hai tác vụ xem sự kiện và ứng tuyển CTV. Quan sát trình duyệt với backend hiện có và máy chủ QA tạm riêng. Không đổi backend, schema, route hay xử lý đăng ký/ứng tuyển.

Score trước: 16/24 — Task path 3 · Truth 4 · Native fit 3 · States 2 · Access 3 · Specificity 1. Khung cũ có liên kết đúng, không bịa dữ liệu, nhưng chỉ là tiêu đề + nút và thiếu nội dung giới thiệu/các ban/liên hệ.

Score sau: 21/24 — Task path 4 · Truth 4 · Native fit 4 · States 4 · Access 3 · Specificity 2. Chưa cho điểm cao tính riêng vì ảnh đều là placeholder; kiểm tra khả năng tiếp cận còn giới hạn bên dưới.

Performance: Not profiled. Build SPA vẫn cảnh báo chunk lớn (khoảng 1,84 MB JS trước gzip); chưa đo LCP/INP/CLS. Ảnh tự tạo nhỏ, có kích thước và lazy loading ngoài hero; không có video/slider tự chạy. Không kết luận hiệu năng tốt từ build hay screenshot.

## Hướng đã thực hiện theo yêu cầu có sẵn

- Sản phẩm: CLB tổ chức sự kiện, giới thiệu cho khách và ứng viên CTV.
- Sử dụng: tìm sự kiện hoặc đợt tuyển trên điện thoại, mở chi tiết bằng URL thật.
- Tính cách: gần gũi, có nhịp, mang không khí hậu trường.
- Điểm nhấn: hình sân khấu lớn và nội dung sự kiện; phần khác dùng chữ/khoảng cách làm phân cấp.
- Dấu riêng: các bước tổ chức trình bày theo lịch chạy chương trình; màu tím và Be Vietnam Pro từ theme FEVeID.

## Đã sửa

- `src/pages/HomePage.tsx`: thay khung tạm bằng đủ các phần theo brief Spectrum, viết React mới.
- `src/layouts/PublicLayout.tsx`: dùng header/footer chung và giữ Outlet + `.page`.
- `src/landing/LandingFrame.tsx`, `LandingHeader.tsx`: cuộn section có chừa header, reset cuộn khi sang trang mới, menu native button + nav, Escape trả focus, skip link, giữ state.from khi đăng nhập.
- `src/landing/DepartmentsSection.tsx`, `EventsSection.tsx`, `RecruitmentCta.tsx`: loading/error/empty phân biệt; retry; partial error không xóa dữ liệu tốt; banner hỏng chuyển sang ảnh dự phòng; sự kiện nội bộ bị loại khỏi landing.
- `src/landing/landing.module.css`: CSS chỉ áp trong landing/publicMain; sửa bộ lọc sự kiện vốn tràn ngang 397px ở viewport 375px, nay rộng khoảng 325px và không đẩy trang rộng ra.
- `src/landing/landingContent.ts`: số liệu null, không dựng thành tích, danh tính hay lời chia sẻ; các mục thiếu thông tin ghi rõ chờ cập nhật. Giá và trạng thái dùng dữ liệu API, lịch/tiền dùng helper có sẵn.

## Giữ theo brief

- Tím #7E00B2 và Be Vietnam Pro là quyết định thương hiệu, không phải finding cần loại bỏ.
- Hai CTA ở hero là yêu cầu rõ của chủ dự án.
- Đánh số 4 bước mang ý nghĩa thứ tự công việc.
- Không slider tự động/carousel, không form mail, không tài nguyên bản quyền của template. Không thay navigation hay theme khu nội bộ.

## Kiểm tra và giới hạn

- `npm run lint`, `npm run build` xanh; detector 16 file, 0 finding, 0 file không đọc được.
- `/` tại 320/375/768/1280/1920px không tràn ngang; `/events`, `/events/3`, `/recruitment` đã mở với backend hiện có ở desktop/mobile. Đã sửa lỗi nút về đầu trang trỏ nhầm sticky header.
- Menu mở/đóng, Escape trả focus, focus outline khi Tab, links/hash từ trang khác, fallback banner, tải/rỗng/lỗi/retry/partial error được quan sát. Mock API dùng nhãn “Kiểm thử”, nằm ngoài code sản phẩm và không commit.
- Phiên thành viên giả lập: header chuyển sang Khu thành viên, 320px không vỡ; `/app` có Ant Layout và không có phần tử landing. Chưa kiểm tra đăng nhập thật hay toàn bộ nghiệp vụ nội bộ.
- Giảm chuyển động: mock matchMedia trước khi ứng dụng khởi động; Motion ghi nhận reduced, nội dung vẫn hiển thị và parallax có transform:none. Chưa bật trực tiếp tùy chọn hệ điều hành. Số liệu thật chưa có nên chưa quan sát bộ đếm trên dữ liệu thật.
- Browser IAB không phản hồi phím zoom, chưa xác minh 200%; chưa kiểm tra screen reader, bảng accessibility/Lighthouse hoặc chế độ tối. Landing hiện chủ động dùng palette sáng như theme hiện tại. DOM probe tùy chọn không chạy được trong read-only DOM scope; không tính là pass. Performance not profiled.

## Nhìn mới và tự kiểm

- Reviewer độc lập chỉ xem ảnh sau + mô tả sản phẩm: hero dễ đọc, nhưng SVG đồng nhất và thiếu ảnh thật khiến trang có thể dùng cho CLB khác. Chú thích được tăng lên 14px. Giữ nguyên nhãn placeholder để không ngụy tạo tính riêng.
- Lượt xác nhận cuối bằng ảnh viewport: reviewer không thấy lỗi thị giác/khả năng đọc nghiêm trọng; ba thẻ ban đã cân đối. Ảnh các ban giống nhau là giới hạn placeholder, chờ tài nguyên riêng của CLB.
- Khoảng trống ảnh ở screenshot toàn trang là ảnh lazy chưa vào viewport; đã kiểm tra lại section các ban sau khi cuộn, ảnh có hiển thị. Sticky header/skip link trong ảnh full-page cần phân biệt với screenshot viewport; đã kiểm tra viewport và sửa anchor đầu trang.
- Không thêm card viền/badge hàng loạt; hành trình là danh sách, các ban/thẻ sự kiện chủ yếu là ảnh + chữ. Tím dùng cho thương hiệu/hành động, badge trạng thái sự kiện luôn có chữ. Các tác vụ chính giữ URL cũ và CTA trong hero.
- Che logo: vẫn có thể là CLB khác vì chưa có tài nguyên thật; đây là giới hạn có chủ đích của brief placeholder. Cần thay ảnh, lời chia sẻ, liên hệ và số liệu đã xác minh trước khi công bố. Không tự bịa dữ liệu để nâng điểm.
