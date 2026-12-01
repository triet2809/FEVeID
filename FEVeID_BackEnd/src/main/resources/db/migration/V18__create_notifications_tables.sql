-- Thông báo (requirements.md 2.7, 3.2, 5.5, 8; Bài 17.2).
-- Thiết kế: MỘT DÒNG CHO MỖI NGƯỜI NHẬN, tạo ngay lúc gửi (notification_recipients). Danh sách người nhận
-- được chốt lúc gửi: người vào CLB/ban sau đó không thấy thông báo cũ, đổi lại đếm "chưa đọc" chỉ là COUNT trên
-- một bảng và thông báo cá nhân / hệ thống dùng chung một cách lưu.
CREATE TABLE notifications(
    id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    -- CLUB = toàn CLB, DEPARTMENT = một hay nhiều ban, PERSONAL = một số người cụ thể (chỉ hệ thống gửi)
    scope VARCHAR(20) NOT NULL,
    -- VARCHAR + CHECK thay vì enum của Postgres: sau này thêm TICKET, RECRUITMENT chỉ cần sửa CHECK ở migration mới
    category VARCHAR(20) NOT NULL,
    title VARCHAR(200) NOT NULL,
    body TEXT NOT NULL,
    -- Đường dẫn nội bộ của frontend (vd "/app/events/5"), không phải URL ngoài
    link VARCHAR(300),
    -- Thông báo quan trọng sẽ được gửi thêm email (Bài 17.4)
    important BOOLEAN NOT NULL DEFAULT FALSE,
    -- NULL = hệ thống tự gửi (không ai sửa/xóa được)
    created_by_member_id BIGINT REFERENCES members(id),
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT chk_notifications_scope CHECK (scope IN ('CLUB', 'DEPARTMENT', 'PERSONAL')),
    CONSTRAINT chk_notifications_category CHECK (category IN ('GENERAL', 'EVENT', 'POINTS', 'SHOP', 'MEMBER'))
);

-- Trang "Đã gửi" của người đăng
CREATE INDEX idx_notifications_created_by ON notifications (created_by_member_id);

-- Các ban được nhắm tới khi scope = DEPARTMENT
CREATE TABLE notification_departments(
    notification_id BIGINT NOT NULL REFERENCES notifications(id) ON DELETE CASCADE,
    department_id BIGINT NOT NULL REFERENCES departments(id),
    PRIMARY KEY (notification_id, department_id)
);

-- Một dòng cho mỗi người nhận. read_at NULL = chưa đọc
CREATE TABLE notification_recipients(
    notification_id BIGINT NOT NULL REFERENCES notifications(id) ON DELETE CASCADE,
    member_id BIGINT NOT NULL REFERENCES members(id),
    read_at TIMESTAMPTZ,
    PRIMARY KEY (notification_id, member_id)
);

-- Hộp thư của một người + đếm chưa đọc: lọc theo member_id (PK bắt đầu bằng notification_id nên không dùng được)
CREATE INDEX idx_notification_recipients_member ON notification_recipients (member_id, read_at);
