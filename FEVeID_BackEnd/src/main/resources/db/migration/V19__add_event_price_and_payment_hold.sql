-- Sự kiện có phí (Bài 18.1, requirements.md 12.1, 12.2).
-- Tiền lưu bằng số nguyên theo đồng (VND không có số lẻ), không dùng số thực: 0.1 + 0.2 != 0.3
ALTER TABLE events ADD COLUMN price BIGINT NOT NULL DEFAULT 0;
ALTER TABLE events ADD CONSTRAINT chk_events_price CHECK ( price >= 0 );

-- Đăng ký sự kiện có phí: chụp lại số tiền lúc đăng ký (HR đổi giá sau cũng không ảnh hưởng người đã giữ chỗ),
-- mã thanh toán ghi trong nội dung chuyển khoản để webhook tìm ra đăng ký (Bài 18.2), hạn giữ chỗ (Bài 18.3).
-- Cả 3 cột cùng NULL (sự kiện miễn phí, đăng ký cũ) hoặc cùng có giá trị
ALTER TABLE registrations
    ADD COLUMN amount BIGINT,
    ADD COLUMN payment_code VARCHAR(20),
    ADD COLUMN payment_expires_at TIMESTAMPTZ;

ALTER TABLE registrations ADD CONSTRAINT chk_registrations_amount CHECK ( amount IS NULL OR amount > 0 );
ALTER TABLE registrations ADD CONSTRAINT chk_registrations_payment_fields CHECK (
    (amount IS NULL AND payment_code IS NULL AND payment_expires_at IS NULL)
    OR (amount IS NOT NULL AND payment_code IS NOT NULL AND payment_expires_at IS NOT NULL) );
-- Chờ thanh toán thì bắt buộc có mã + hạn
ALTER TABLE registrations ADD CONSTRAINT chk_registrations_pending_payment CHECK (
    status <> 'PENDING_PAYMENT' OR payment_code IS NOT NULL );

-- Một mã chỉ trỏ tới đúng một đăng ký, kể cả đăng ký đã hết hạn (tiền đến muộn vẫn tìm ra được)
CREATE UNIQUE INDEX uq_registrations_payment_code ON registrations (payment_code) WHERE payment_code IS NOT NULL;
-- Job hết hạn giữ chỗ (Bài 18.3) chỉ quét các dòng đang chờ
CREATE INDEX idx_registrations_pending_expiry ON registrations (payment_expires_at)
    WHERE status = 'PENDING_PAYMENT';
