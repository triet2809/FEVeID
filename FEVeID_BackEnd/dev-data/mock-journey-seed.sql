-- CHỈ DÙNG CHO DB DEV (container feveid-postgres của compose.yaml). KHÔNG chạy trên production.
-- Cách chạy (PowerShell hoặc terminal Mac, đứng ở gốc repo; backend phải đã chạy ít nhất 1 lần để có V17):
--   docker cp FEVeID_BackEnd/dev-data/mock-journey-seed.sql feveid-postgres:/tmp/mock.sql
--   docker exec feveid-postgres psql -U postgres -d FEVeID -v ON_ERROR_STOP=1 -f /tmp/mock.sql
-- (dùng docker cp + -f thay vì pipe "< file": PowerShell 5.1 đổi bảng mã khi pipe → hỏng tiếng Việt)
-- Chạy lại nhiều lần được: script tự xóa dữ liệu thử cũ trước (giống mock-journey-cleanup.sql).
--
-- ===== Bước 1: xóa dữ liệu thử cũ =====
-- (point_transactions, member_changes chỉ cho thêm → tạm tắt trigger bằng session_replication_role, chỉ dev)
BEGIN;
SET LOCAL session_replication_role = replica;

CREATE TEMP TABLE mock_members ON COMMIT DROP AS
    SELECT m.id FROM members m JOIN accounts a ON a.id = m.account_id WHERE a.email LIKE '%@mock.feveid.local';
CREATE TEMP TABLE mock_events ON COMMIT DROP AS
    SELECT id FROM events WHERE name LIKE '[Mock] %';

DELETE FROM point_transactions
    WHERE member_id IN (SELECT id FROM mock_members) OR event_id IN (SELECT id FROM mock_events);
DELETE FROM member_changes WHERE member_id IN (SELECT id FROM mock_members);
DELETE FROM department_memberships WHERE member_id IN (SELECT id FROM mock_members);
DELETE FROM event_phases WHERE event_id IN (SELECT id FROM mock_events);
DELETE FROM events WHERE id IN (SELECT id FROM mock_events);
DELETE FROM members WHERE id IN (SELECT id FROM mock_members);
DELETE FROM accounts WHERE email LIKE '%@mock.feveid.local';
-- Ban thử: chỉ xóa khi không còn ai (thật) đang/đã ở ban đó
DELETE FROM departments d
    WHERE d.description = 'mock-data'
      AND NOT EXISTS (SELECT 1 FROM department_memberships dm WHERE dm.department_id = d.id);

COMMIT;

-- ===== Bước 2: nạp dữ liệu thử =====
-- Dữ liệu thử cho trang Personal Journey (Bài 16.3).
-- 3 thành viên thử (không đăng nhập được: password_hash không phải BCrypt) → HR xem qua trang Thành viên:
--   Lê Minh Châu  : hành trình dài, chuyển ban, lên Phó ban, trở thành BCN, 3 sự kiện (3 kỳ)
--   Phạm Quốc Bảo : gán nhầm ban rồi sửa trong ngày, chính thức rồi tạm nghỉ, 2 sự kiện
--   Đỗ Thu Hà     : CTV mới, chưa có gì ngoài ngày gia nhập
BEGIN;
DO $$
DECLARE
    hr_id BIGINT;
    t_spring BIGINT; t_summer BIGINT; t_fall BIGINT;
    d_media BIGINT; d_events BIGINT; d_logistics BIGINT;
    e_workshop BIGINT; e_camp BIGINT; e_concert BIGINT;
    chau BIGINT; bao BIGINT; ha BIGINT;
    acc BIGINT;
BEGIN
    -- Người ghi lịch sử: HR đầu tiên trong DB (null nếu không có)
    SELECT m.id INTO hr_id FROM members m JOIN accounts a ON a.id = m.account_id
        WHERE a.role = 'HR' ORDER BY m.id LIMIT 1;

    -- Kỳ 2026 theo lịch cố định (tạo nếu chưa có)
    INSERT INTO terms(name, start_date, end_date) SELECT 'Spring 2026', '2026-01-01', '2026-04-30'
        WHERE NOT EXISTS (SELECT 1 FROM terms WHERE daterange(start_date, end_date, '[]') @> DATE '2026-03-15');
    INSERT INTO terms(name, start_date, end_date) SELECT 'Summer 2026', '2026-05-01', '2026-08-31'
        WHERE NOT EXISTS (SELECT 1 FROM terms WHERE daterange(start_date, end_date, '[]') @> DATE '2026-07-20');
    INSERT INTO terms(name, start_date, end_date) SELECT 'Fall 2026', '2026-09-01', '2026-12-31'
        WHERE NOT EXISTS (SELECT 1 FROM terms WHERE daterange(start_date, end_date, '[]') @> DATE '2026-11-15');
    SELECT id INTO t_spring FROM terms WHERE daterange(start_date, end_date, '[]') @> DATE '2026-03-15';
    SELECT id INTO t_summer FROM terms WHERE daterange(start_date, end_date, '[]') @> DATE '2026-07-20';
    SELECT id INTO t_fall FROM terms WHERE daterange(start_date, end_date, '[]') @> DATE '2026-11-15';

    -- Ban thử (dùng lại nếu đã có cùng tên)
    INSERT INTO departments(name, description) SELECT 'Truyền thông', 'mock-data'
        WHERE NOT EXISTS (SELECT 1 FROM departments WHERE name = 'Truyền thông');
    INSERT INTO departments(name, description) SELECT 'Sự kiện', 'mock-data'
        WHERE NOT EXISTS (SELECT 1 FROM departments WHERE name = 'Sự kiện');
    INSERT INTO departments(name, description) SELECT 'Hậu cần', 'mock-data'
        WHERE NOT EXISTS (SELECT 1 FROM departments WHERE name = 'Hậu cần');
    SELECT id INTO d_media FROM departments WHERE name = 'Truyền thông';
    SELECT id INTO d_events FROM departments WHERE name = 'Sự kiện';
    SELECT id INTO d_logistics FROM departments WHERE name = 'Hậu cần';

    -- Sự kiện thử (bản nháp, chỉ để có tên + giờ kết thúc cho Journey)
    INSERT INTO events(name, check_in_secret) VALUES ('[Mock] Workshop Thiết kế poster', decode(md5(random()::text), 'hex'))
        RETURNING id INTO e_workshop;
    INSERT INTO event_phases(event_id, name, starts_at, kind) VALUES
        (e_workshop, 'Sắp diễn ra', '2026-03-01T01:00:00Z', 'UPCOMING'),
        (e_workshop, 'Đang diễn ra', '2026-03-14T01:00:00Z', 'ONGOING'),
        (e_workshop, 'Đã kết thúc', '2026-03-14T10:00:00Z', 'COMPLETED');
    INSERT INTO events(name, check_in_secret) VALUES ('[Mock] Hội trại Hè 2026', decode(md5(random()::text), 'hex'))
        RETURNING id INTO e_camp;
    INSERT INTO event_phases(event_id, name, starts_at, kind) VALUES
        (e_camp, 'Sắp diễn ra', '2026-07-01T01:00:00Z', 'UPCOMING'),
        (e_camp, 'Đang diễn ra', '2026-07-18T23:00:00Z', 'ONGOING'),
        (e_camp, 'Đã kết thúc', '2026-07-20T09:00:00Z', 'COMPLETED');
    INSERT INTO events(name, check_in_secret) VALUES ('[Mock] Đêm nhạc Acoustic', decode(md5(random()::text), 'hex'))
        RETURNING id INTO e_concert;
    INSERT INTO event_phases(event_id, name, starts_at, kind) VALUES
        (e_concert, 'Sắp diễn ra', '2026-11-01T01:00:00Z', 'UPCOMING'),
        (e_concert, 'Đang diễn ra', '2026-11-14T12:00:00Z', 'ONGOING'),
        (e_concert, 'Đã kết thúc', '2026-11-14T17:30:00Z', 'COMPLETED');  -- 00:30 ngày 15/11 giờ VN

    -- ===== Lê Minh Châu =====
    INSERT INTO accounts(email, password_hash, role) VALUES ('chau@mock.feveid.local', 'mock-no-login', 'PRESIDENT')
        RETURNING id INTO acc;
    INSERT INTO members(account_id, full_name, student_code, member_status, joined_at)
        VALUES (acc, 'Lê Minh Châu', 'MOCK001', 'ACTIVE', '2026-01-15') RETURNING id INTO chau;
    INSERT INTO member_changes(member_id, type, from_value, to_value, changed_by_member_id, changed_at) VALUES
        (chau, 'ROLE', NULL, 'MEMBER', hr_id, '2026-01-15T02:00:00Z'),
        (chau, 'STATUS', NULL, 'CTV', hr_id, '2026-01-15T02:00:00Z'),
        (chau, 'STATUS', 'CTV', 'ACTIVE', hr_id, '2026-03-01T03:00:00Z'),
        (chau, 'ROLE', 'MEMBER', 'PRESIDENT', hr_id, '2026-09-05T03:00:00Z');
    INSERT INTO department_memberships(member_id, department_id, position, start_date, end_date) VALUES
        (chau, d_media, 'MEMBER', '2026-01-20', '2026-06-30'),
        (chau, d_events, 'VICE_LEADER', '2026-06-30', NULL);
    INSERT INTO point_transactions(member_id, term_id, amount, type, event_id, created_at) VALUES
        (chau, t_spring, 1, 'ATTEND', e_workshop, '2026-03-15T02:00:00Z'),
        (chau, t_summer, 2, 'SUPPORT', e_camp, '2026-07-21T02:00:00Z'),
        (chau, t_fall, 4, 'ORGANIZE', e_concert, '2026-11-15T03:00:00Z');

    -- ===== Phạm Quốc Bảo =====
    INSERT INTO accounts(email, password_hash) VALUES ('bao@mock.feveid.local', 'mock-no-login') RETURNING id INTO acc;
    INSERT INTO members(account_id, full_name, student_code, member_status, joined_at)
        VALUES (acc, 'Phạm Quốc Bảo', 'MOCK002', 'INACTIVE', '2026-02-10') RETURNING id INTO bao;
    INSERT INTO member_changes(member_id, type, from_value, to_value, changed_by_member_id, changed_at) VALUES
        (bao, 'ROLE', NULL, 'MEMBER', hr_id, '2026-02-10T02:00:00Z'),
        (bao, 'STATUS', NULL, 'CTV', hr_id, '2026-02-10T02:00:00Z'),
        (bao, 'STATUS', 'CTV', 'ACTIVE', hr_id, '2026-04-01T03:00:00Z'),
        (bao, 'STATUS', 'ACTIVE', 'INACTIVE', hr_id, '2026-10-15T03:00:00Z');
    -- Gán nhầm Hậu cần rồi sửa sang Truyền thông ngay trong ngày 15/02 (ca lỗi thứ tự đã sửa ở #81)
    INSERT INTO department_memberships(member_id, department_id, position, start_date, end_date) VALUES
        (bao, d_logistics, 'MEMBER', '2026-02-15', '2026-02-15'),
        (bao, d_media, 'MEMBER', '2026-02-15', '2026-10-15');
    INSERT INTO point_transactions(member_id, term_id, amount, type, event_id, created_at) VALUES
        (bao, t_spring, 1, 'ATTEND', e_workshop, '2026-03-15T02:00:00Z'),
        (bao, t_summer, 1, 'ATTEND', e_camp, '2026-07-21T02:00:00Z');

    -- ===== Đỗ Thu Hà =====
    INSERT INTO accounts(email, password_hash) VALUES ('ha@mock.feveid.local', 'mock-no-login') RETURNING id INTO acc;
    INSERT INTO members(account_id, full_name, student_code, joined_at)
        VALUES (acc, 'Đỗ Thu Hà', 'MOCK003', '2026-11-20') RETURNING id INTO ha;
    INSERT INTO member_changes(member_id, type, from_value, to_value, changed_by_member_id, changed_at) VALUES
        (ha, 'ROLE', NULL, 'MEMBER', hr_id, '2026-11-20T02:00:00Z'),
        (ha, 'STATUS', NULL, 'CTV', hr_id, '2026-11-20T02:00:00Z');

    RAISE NOTICE 'Mock journey: Châu id=%, Bảo id=%, Hà id=%', chau, bao, ha;
END $$;
COMMIT;
