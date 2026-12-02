-- Bỏ "Ban phụ trách" khỏi đề xuất sự kiện (chốt 03/12): sự kiện thuộc cả CLB, form đề xuất không hỏi ban nữa
ALTER TABLE event_proposals DROP COLUMN department_id;
