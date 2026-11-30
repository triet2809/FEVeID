-- Lịch sử vai trò CLB (accounts.role) và trạng thái thành viên (members.member_status) cho Personal Journey
-- (requirements.md 2.3, Bài 16.1). Hai cột đó bị GHI ĐÈ mỗi lần đổi nên tự nó không có lịch sử;
-- bảng này ghi thêm một dòng mỗi lần đổi, giống sổ cái điểm (V12): chỉ thêm, không sửa/xóa.
-- Lịch sử ban + chức vụ trong ban đã có sẵn trong department_memberships (start_date / end_date).
CREATE TABLE member_changes(
    id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    member_id BIGINT NOT NULL REFERENCES members(id),
    type VARCHAR(20) NOT NULL,
    -- NULL = giá trị ban đầu lúc tạo tài khoản (chưa có giá trị trước đó)
    from_value VARCHAR(30),
    to_value VARCHAR(30) NOT NULL,
    -- HR thực hiện; NULL = hệ thống (tài khoản HR đầu tiên, dữ liệu dev)
    changed_by_member_id BIGINT REFERENCES members(id),
    changed_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT chk_member_changes_type CHECK (type IN ('ROLE', 'STATUS')),
    -- Không ghi dòng "đổi" mà giá trị không đổi
    CONSTRAINT chk_member_changes_differs CHECK (from_value IS NULL OR from_value <> to_value)
);

-- Journey của một thành viên: đọc theo thứ tự thời gian
CREATE INDEX idx_member_changes_member ON member_changes (member_id, changed_at);

-- Chỉ thêm, không sửa/xóa: chặn ở DB như point_transactions (TRUNCATE vẫn chạy được nên test dọn bảng được)
CREATE FUNCTION forbid_member_change_update() RETURNS trigger AS $$
BEGIN
    RAISE EXCEPTION 'member_changes chỉ được thêm, không được sửa hoặc xóa';
END;
$$ LANGUAGE plpgsql;

CREATE TRIGGER trg_member_changes_append_only
    BEFORE UPDATE OR DELETE ON member_changes
    FOR EACH ROW EXECUTE FUNCTION forbid_member_change_update();
