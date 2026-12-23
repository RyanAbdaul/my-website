-- InstaPay details the admin edits. No row means "not edited yet": the server's app.payments.instapay.* settings apply.
CREATE TABLE payment_settings (
    id               INTEGER PRIMARY KEY CHECK (id = 1),
    instapay_address VARCHAR(255),
    instapay_phone   VARCHAR(20),
    instapay_qr_url  VARCHAR(1000),
    updated_at       TIMESTAMPTZ NOT NULL DEFAULT now()
);
