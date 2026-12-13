CREATE TABLE razorpay_orders (
 order_id VARCHAR(100) PRIMARY KEY,
 document_id BIGINT NOT NULL REFERENCES billing_documents(id),
 amount_paise BIGINT NOT NULL CHECK(amount_paise > 0),
 payment_id VARCHAR(100) UNIQUE,
 status VARCHAR(20) NOT NULL DEFAULT 'CREATED' CHECK(status IN ('CREATED','PAID','REVIEW')),
 created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);
