ALTER TABLE payments
    MODIFY COLUMN razorpay_order_id VARCHAR(100) NULL,
    ADD COLUMN payment_method VARCHAR(20) NOT NULL DEFAULT 'RAZORPAY';

CREATE INDEX idx_payments_method_status_created
    ON payments (payment_method, status, created_at);
