-- Shop đổi quà (requirements.md 11.3–11.5, Bài 15). Mỗi kỳ có một gian hàng riêng (terms.shop_open):
-- quà của kỳ nào đổi bằng điểm của kỳ đó

-- Một phần quà trưng bày trong gian hàng của một kỳ
CREATE TABLE rewards(
    id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    term_id BIGINT NOT NULL REFERENCES terms(id),
    name VARCHAR(200) NOT NULL,
    description VARCHAR(2000),
    image_url VARCHAR(500),
    point_cost INTEGER NOT NULL,
    -- Tổng số lượng HR đặt. KHÔNG có cột "còn lại": còn lại = quantity - số lượt đổi RESERVED/DELIVERED,
    -- tính lúc đọc (giống sổ cái điểm không lưu số dư) nên không bao giờ lệch nhau
    quantity INTEGER NOT NULL,
    -- Mỗi người đổi tối đa bao nhiêu lượt; NULL = không giới hạn
    limit_per_member INTEGER,
    -- Ẩn: member không thấy, không đổi được; lượt đã đổi vẫn giữ nguyên
    hidden BOOLEAN NOT NULL DEFAULT FALSE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT chk_rewards_point_cost CHECK (point_cost > 0),
    CONSTRAINT chk_rewards_quantity CHECK (quantity >= 0),
    CONSTRAINT chk_rewards_limit CHECK (limit_per_member IS NULL OR limit_per_member > 0)
);

-- Trong một gian hàng không có 2 món trùng tên
CREATE UNIQUE INDEX uq_rewards_term_name ON rewards (term_id, LOWER(name));

-- Một lượt đổi = đúng 1 món. RESERVED -> DELIVERED (trao ở buổi tổng kết), hoặc CANCELLED (hoàn điểm)
CREATE TABLE redemptions(
    id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    reward_id BIGINT NOT NULL REFERENCES rewards(id),
    member_id BIGINT NOT NULL REFERENCES members(id),
    status VARCHAR(20) NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    delivered_at TIMESTAMPTZ,
    delivered_by_member_id BIGINT REFERENCES members(id),
    cancelled_at TIMESTAMPTZ,
    -- null = member tự hủy; có giá trị = HR/BCN hủy giúp
    cancelled_by_member_id BIGINT REFERENCES members(id),
    CONSTRAINT chk_redemptions_status CHECK (status IN ('RESERVED', 'DELIVERED', 'CANCELLED')),
    -- Thời điểm trao/hủy có giá trị <=> đúng trạng thái đó
    CONSTRAINT chk_redemptions_delivered CHECK ((status = 'DELIVERED') = (delivered_at IS NOT NULL)),
    CONSTRAINT chk_redemptions_cancelled CHECK ((status = 'CANCELLED') = (cancelled_at IS NOT NULL))
);

-- Đếm lượt đang giữ của một món (còn lại, giới hạn mỗi người) + "quà của tôi"
CREATE INDEX idx_redemptions_reward_status ON redemptions (reward_id, status);
CREATE INDEX idx_redemptions_member ON redemptions (member_id);

-- Sổ cái ghi rõ đổi/hoàn lượt nào (requirements 11.3: lịch sử "đổi quà gì").
-- ADD COLUMN / ADD CONSTRAINT không phải UPDATE từng dòng nên trigger chỉ-thêm của V12 không chặn
ALTER TABLE point_transactions ADD COLUMN redemption_id BIGINT REFERENCES redemptions(id);

-- REDEEM/REFUND phải gắn lượt đổi; loại khác thì không
ALTER TABLE point_transactions ADD CONSTRAINT chk_point_tx_redemption
    CHECK ((type IN ('REDEEM', 'REFUND')) = (redemption_id IS NOT NULL));

-- Mỗi lượt đổi trừ điểm đúng 1 lần và hoàn điểm tối đa 1 lần. Lưới an toàn cuối cùng:
-- lỡ có lỗi khiến hủy chạy 2 lần thì DB từ chối dòng REFUND thứ hai
CREATE UNIQUE INDEX uq_point_tx_redemption_type ON point_transactions (redemption_id, type)
    WHERE redemption_id IS NOT NULL;
