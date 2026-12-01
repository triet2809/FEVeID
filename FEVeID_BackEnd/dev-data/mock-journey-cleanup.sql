-- CHỈ DÙNG CHO DB DEV. Cách chạy giống mock-journey-seed.sql, thay tên file:
--   docker cp FEVeID_BackEnd/dev-data/mock-journey-cleanup.sql feveid-postgres:/tmp/mock-clean.sql
--   docker exec feveid-postgres psql -U postgres -d FEVeID -v ON_ERROR_STOP=1 -f /tmp/mock-clean.sql
--
-- Xóa dữ liệu thử Personal Journey (chỉ những gì mock-journey-seed.sql tạo):
-- email @mock.feveid.local, sự kiện tên "[Mock] ...", ban có description = 'mock-data'.
-- point_transactions và member_changes có trigger "chỉ thêm, không xóa" (V12, V17) → tạm tắt trigger trong
-- transaction này bằng session_replication_role (chỉ superuser postgres làm được, chỉ dùng cho dữ liệu dev)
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
