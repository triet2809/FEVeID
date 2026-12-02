-- Giao dịch tiền vào do SePay báo qua webhook (Bài 18.2, requirements.md 12.1).
-- Lưu MỌI giao dịch nhận được, kể cả không khớp đăng ký nào: đây là danh sách đối soát cho HR (Bài 18.4)
-- và là bằng chứng "đã nhận tiền" khi có khiếu nại. Chỉ thêm, không sửa nội dung giao dịch
CREATE TABLE payment_transactions
(
    id               BIGSERIAL PRIMARY KEY,
    -- "id" trong body webhook của SePay. SePay có thể gửi lại cùng một giao dịch nhiều lần (tự gửi lại khi
    -- timeout, HR bấm gửi lại) -> UNIQUE để mỗi giao dịch chỉ được xử lý đúng một lần
    provider_tx_id   BIGINT       NOT NULL,
    amount           BIGINT       NOT NULL,
    -- Nội dung chuyển khoản nguyên văn (ngân hàng hay chèn thêm chữ trước/sau mã)
    content          TEXT,
    gateway          VARCHAR(50),
    account_number   VARCHAR(30),
    reference_code   VARCHAR(100),
    -- Giờ ngân hàng ghi nhận (SePay gửi "yyyy-MM-dd HH:mm:ss" giờ VN, không có múi giờ); NULL nếu không đọc được
    transferred_at   TIMESTAMPTZ,
    received_at      TIMESTAMPTZ  NOT NULL,
    -- Mã FEV... tìm được trong nội dung (NULL = không có mã)
    payment_code     VARCHAR(20),
    -- Đăng ký mà mã trỏ tới (NULL = không có mã / mã không khớp đăng ký nào)
    registration_id  BIGINT REFERENCES registrations (id),
    outcome          VARCHAR(20)  NOT NULL,

    CONSTRAINT uq_payment_transactions_provider_tx UNIQUE (provider_tx_id),
    CONSTRAINT chk_payment_transactions_amount CHECK ( amount > 0 ),
    CONSTRAINT chk_payment_transactions_outcome CHECK ( outcome IN
        ('MATCHED', 'OVERPAID', 'UNDERPAID', 'NOT_PENDING', 'NO_CODE', 'UNKNOWN_CODE') ),
    -- Có đăng ký <=> mã khớp một đăng ký
    CONSTRAINT chk_payment_transactions_registration CHECK (
        (outcome IN ('NO_CODE', 'UNKNOWN_CODE')) = (registration_id IS NULL) ),
    CONSTRAINT chk_payment_transactions_code CHECK ( outcome = 'NO_CODE' OR payment_code IS NOT NULL )
);

CREATE INDEX idx_payment_transactions_registration ON payment_transactions (registration_id)
    WHERE registration_id IS NOT NULL;
