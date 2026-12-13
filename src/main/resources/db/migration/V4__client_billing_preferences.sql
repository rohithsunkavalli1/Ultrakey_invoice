ALTER TABLE clients
    ADD COLUMN payment_due_days INTEGER,
    ADD COLUMN quotation_valid_days INTEGER,
    ADD COLUMN billing_frequency VARCHAR(20)
        NOT NULL DEFAULT 'ONE_TIME';

ALTER TABLE clients
    ADD CONSTRAINT chk_client_due_days
        CHECK (payment_due_days BETWEEN 0 AND 3650),
    ADD CONSTRAINT chk_client_valid_days
        CHECK (quotation_valid_days BETWEEN 0 AND 3650),
    ADD CONSTRAINT chk_client_billing_frequency
        CHECK (billing_frequency IN (
            'ONE_TIME', 'MONTHLY', 'QUARTERLY', 'YEARLY'
        ));