-- Đối soát giao dịch tiền vào (Bài 18.4, requirements.md 12.2: "giao dịch sai số tiền/sai nội dung được đưa vào
-- danh sách để HR đối soát thủ công"). Mọi kết quả trừ MATCHED cần HR xem; HR xử lý xong thì ghi lại cách xử lý.
-- Nội dung giao dịch (V20) vẫn giữ nguyên, chỉ thêm phần "đã xử lý thế nào"
ALTER TABLE payment_transactions
    -- NULL = chưa xử lý. CONFIRMED_REGISTRATION = dùng tiền này xác nhận một đăng ký đang chờ thanh toán;
    -- REFUNDED = đã chuyển trả (toàn bộ, hoặc phần thừa) ngoài hệ thống; NO_ACTION = đã xem, không cần làm gì
    ADD COLUMN resolution               VARCHAR(30),
    -- Bắt buộc khi xử lý: tiền thì phải để lại lý do (ai chuyển, đã hoàn qua đâu...)
    ADD COLUMN resolution_note          VARCHAR(500),
    -- Đăng ký được xác nhận bằng giao dịch này. Có thể KHÁC registration_id (đăng ký mà mã trong nội dung trỏ tới):
    -- vd tiền về sau khi đăng ký cũ đã hết hạn, người đó đăng ký lại, HR dùng tiền cũ xác nhận đăng ký mới
    ADD COLUMN resolved_registration_id BIGINT REFERENCES registrations (id),
    ADD COLUMN resolved_at              TIMESTAMPTZ,
    ADD COLUMN resolved_by_member_id    BIGINT REFERENCES members (id),

    ADD CONSTRAINT chk_payment_transactions_resolution CHECK ( resolution IS NULL OR resolution IN
        ('CONFIRMED_REGISTRATION', 'REFUNDED', 'NO_ACTION') ),
    -- Bốn cột cùng NULL (chưa xử lý) hoặc cùng có giá trị (đã xử lý)
    ADD CONSTRAINT chk_payment_transactions_resolved_together CHECK (
        (resolution IS NULL) = (resolution_note IS NULL)
            AND (resolution IS NULL) = (resolved_at IS NULL)
            AND (resolution IS NULL) = (resolved_by_member_id IS NULL) ),
    -- Có đăng ký được xác nhận <=> cách xử lý là CONFIRMED_REGISTRATION. COALESCE vì resolution NULL thì phép so
    -- sánh ra NULL, mà CHECK coi NULL là đạt -> chưa xử lý vẫn gắn được đăng ký nếu không có COALESCE
    ADD CONSTRAINT chk_payment_transactions_resolved_registration CHECK (
        COALESCE(resolution = 'CONFIRMED_REGISTRATION', FALSE) = (resolved_registration_id IS NOT NULL) ),
    -- MATCHED đã tự xác nhận đúng số tiền, không có gì để đối soát
    ADD CONSTRAINT chk_payment_transactions_matched_unresolved CHECK ( outcome <> 'MATCHED' OR resolution IS NULL );

-- Trang đối soát mở mặc định ở "Cần xử lý": chỉ các giao dịch chưa xử lý và không phải MATCHED
CREATE INDEX idx_payment_transactions_needs_review ON payment_transactions (received_at DESC)
    WHERE resolution IS NULL AND outcome <> 'MATCHED';
