# Ảnh landing FEVeID

Các SVG ở đây được vẽ mới bằng hình học đơn giản, không sử dụng tài nguyên Spectrum. Đây là ảnh chờ thay, không phải ảnh sự kiện thật. Có thể giữ làm ảnh dự phòng.

| File | Kích thước khuyến nghị | Tỉ lệ | Vị trí |
| --- | --- | --- | --- |
| `hero.svg` | 1440 × 1500 | 24:25 | Sân khấu lớn đầu trang; ảnh bị cắt ngang trên điện thoại |
| `about.svg` | 1200 × 900 | 4:3 | Giới thiệu, nên dùng ảnh hậu trường/tập thể |
| `ban-default.svg` | 800 × 600 | 4:3 | Ảnh mặc định của ban |
| `achievement-1.svg` | 1200 × 900 | 4:3 | Thành tích, nên dùng ảnh có quyền sử dụng của CLB |
| `event-default.svg` | 1200 × 750 | 8:5 | Banner sự kiện khi API thiếu ảnh/ảnh không tải được |

Dùng WebP/AVIF hoặc JPEG đã nén (hero dưới 300 KB, các ảnh khác dưới 150 KB). Đặt file tại đây rồi sửa đường dẫn, mô tả ảnh và chú thích trong `src/landing/landingContent.ts`. Không đổi đuôi JPEG thành SVG. Hero giữ vùng chủ thể ở giữa để crop được trên mobile. Ảnh các ban riêng được ánh xạ theo đúng tên API qua `departmentImages`.

Các số liệu `landingStats` đang là `null`: chỉ điền số đã xác nhận. Sau khi có số, hiệu ứng chạy số tự hoạt động; bật giảm chuyển động thì hiển thị số cuối ngay. Điền `landingAchievements`, `landingTestimonials` bằng thông tin có thật và được phép công bố. Điền email, địa chỉ, fanpage, mạng xã hội trong `landingContact`; mục chưa có sẽ ghi “CLB đang cập nhật”. Không có form gửi mail hoặc liên kết mạng xã hội giả.

Hero hiện chỉ dùng ảnh, không tải video, không có slider tự chạy. Nếu thay bằng ảnh thật, nhớ cập nhật `hero.imageAlt` và `hero.imageCaption` để bỏ nhãn hình minh họa.
