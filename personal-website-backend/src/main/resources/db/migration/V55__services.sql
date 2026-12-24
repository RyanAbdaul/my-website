-- Freelance services: server plans and extras priced in dollars, the dollar's price in pounds, and clients' requests.

-- What Contabo charges for a server paid month by month, 14% Egyptian VAT included (checked 2026-12-24).
CREATE TABLE service_plans (
    code       VARCHAR(32) PRIMARY KEY,
    position   INTEGER       NOT NULL,
    vcpu       INTEGER       NOT NULL,
    ram_gb     INTEGER       NOT NULL,
    disk_gb    INTEGER       NOT NULL,
    usd_month  NUMERIC(8, 2) NOT NULL CHECK (usd_month >= 0),
    usd_setup  NUMERIC(8, 2) NOT NULL DEFAULT 0 CHECK (usd_setup >= 0),
    usd_backup NUMERIC(8, 2) NOT NULL DEFAULT 0 CHECK (usd_backup >= 0),
    active     BOOLEAN       NOT NULL DEFAULT TRUE
);
INSERT INTO service_plans (code, position, vcpu, ram_gb, disk_gb, usd_month, usd_setup, usd_backup) VALUES
    ('SMALL',  1, 4,  8,  100, 8.78,  2.74, 2.28),
    ('MEDIUM', 2, 6,  12, 200, 11.34, 0,    4.56),
    ('LARGE',  3, 8,  24, 300, 21.20, 0,    6.84),
    ('XLARGE', 4, 12, 48, 400, 36.94, 0,    9.18),
    ('HUGE',   5, 16, 64, 500, 54.72, 0,    11.40);

-- `adds` puts a part of the chosen plan on top of the price: its backup price, or a second server like it.
CREATE TABLE service_extras (
    code     VARCHAR(32) PRIMARY KEY,
    position INTEGER       NOT NULL,
    period   VARCHAR(8)    NOT NULL CHECK (period IN ('MONTH', 'YEAR', 'ONCE')),
    usd      NUMERIC(8, 2) NOT NULL CHECK (usd >= 0),
    adds     VARCHAR(8) CHECK (adds IN ('BACKUP', 'SERVER')),
    active   BOOLEAN       NOT NULL DEFAULT TRUE
);
INSERT INTO service_extras (code, position, period, usd, adds) VALUES
    ('MANAGED',       0,  'MONTH', 5,  NULL),
    ('BACKUPS',       1,  'MONTH', 0,  'BACKUP'),
    ('FIREWALL',      2,  'ONCE',  5,  NULL),
    ('DDOS_CDN',      3,  'ONCE',  5,  NULL),
    ('MONITORING',    4,  'MONTH', 2,  NULL),
    ('DATABASE',      5,  'MONTH', 5,  NULL),
    ('LOAD_BALANCER', 6,  'MONTH', 8,  'SERVER'),
    ('CACHING',       7,  'ONCE',  8,  NULL),
    ('DOMAIN',        8,  'YEAR',  13, NULL),
    ('EMAIL',         9,  'ONCE',  5,  NULL),
    ('ADMIN_PANEL',   10, 'ONCE',  20, NULL),
    ('PAYMENTS',      11, 'ONCE',  25, NULL),
    ('LANGUAGES',     12, 'ONCE',  12, NULL),
    ('SEO',           13, 'ONCE',  8,  NULL);

-- One row, refreshed by the server. The last known rate stays when the rate service is down.
CREATE TABLE exchange_rate (
    id         SMALLINT PRIMARY KEY CHECK (id = 1),
    usd_to_egp NUMERIC(12, 4) NOT NULL,
    updated_at TIMESTAMPTZ    NOT NULL
);
INSERT INTO exchange_rate (id, usd_to_egp, updated_at) VALUES (1, 53.8974, '2026-12-24T00:00:00Z');

CREATE TABLE service_requests (
    id          UUID PRIMARY KEY,
    service     VARCHAR(32)  NOT NULL,
    plan        VARCHAR(32),
    full_name   VARCHAR(120) NOT NULL,
    phone       VARCHAR(32)  NOT NULL,
    email       VARCHAR(255) NOT NULL,
    description TEXT         NOT NULL,
    sample_url  VARCHAR(500),
    usd_to_egp  NUMERIC(12, 4),
    amount_due  NUMERIC(12, 2) CHECK (amount_due > 0),
    status      VARCHAR(32)  NOT NULL,
    admin_note  TEXT,
    created_at  TIMESTAMPTZ  NOT NULL,
    deleted_at  TIMESTAMPTZ
);
CREATE INDEX idx_service_requests_created ON service_requests (created_at DESC);

-- The prices the client saw, kept as they were on that day.
CREATE TABLE service_request_lines (
    request_id UUID           NOT NULL REFERENCES service_requests (id) ON DELETE CASCADE,
    position   INTEGER        NOT NULL,
    code       VARCHAR(32)    NOT NULL,
    period     VARCHAR(8)     NOT NULL,
    egp        NUMERIC(12, 2) NOT NULL,
    PRIMARY KEY (request_id, position)
);

CREATE TABLE service_request_files (
    request_id UUID         NOT NULL REFERENCES service_requests (id) ON DELETE CASCADE,
    position   INTEGER      NOT NULL,
    file_key   VARCHAR(255) NOT NULL,
    file_name  VARCHAR(255) NOT NULL,
    file_size  BIGINT       NOT NULL,
    PRIMARY KEY (request_id, position)
);

-- Clients pay like students do: a transfer, a screenshot, and the admin's approval. One open payment at a time.
ALTER TABLE payment_requests ADD COLUMN service_request_id UUID REFERENCES service_requests (id) ON DELETE SET NULL;
CREATE UNIQUE INDEX uq_payment_requests_service_pending ON payment_requests (service_request_id) WHERE status = 'PENDING';
