ALTER TABLE payments
    ADD COLUMN refund_id VARCHAR(100) NULL,
    ADD COLUMN refund_status VARCHAR(30) NULL;