-- Extras can have a fixed price in pounds (the admin's own work) or one in dollars (what other companies charge).
ALTER TABLE service_extras RENAME COLUMN usd TO price;
ALTER TABLE service_extras ALTER COLUMN price TYPE NUMERIC(10, 2);
ALTER TABLE service_extras ADD COLUMN currency VARCHAR(3) NOT NULL DEFAULT 'USD' CHECK (currency IN ('USD', 'EGP'));
-- Whose price it is, when the client pays exactly what another company charges.
ALTER TABLE service_extras ADD COLUMN provider VARCHAR(32);
-- At most one extra of a group can be chosen.
ALTER TABLE service_extras ADD COLUMN choice VARCHAR(32);

UPDATE service_extras SET currency = 'EGP', price = 100  WHERE code = 'ADMIN_PANEL';
UPDATE service_extras SET currency = 'EGP', price = 200  WHERE code IN ('LANGUAGES', 'SEO');
UPDATE service_extras SET currency = 'EGP', price = 1000 WHERE code = 'PAYMENTS';

-- What Contabo offers itself, at its own price with 14% VAT (checked 2026-12-24). The firewall and the attack
-- protection come with every server; the load balancer is free while it is in their Labs, so only the second server costs.
UPDATE service_extras SET provider = 'Contabo' WHERE code = 'BACKUPS';
UPDATE service_extras SET provider = 'Contabo', price = 0 WHERE code IN ('FIREWALL', 'DDOS_CDN', 'LOAD_BALANCER');
UPDATE service_extras SET provider = 'Contabo', price = 17.09 WHERE code = 'MONITORING';
UPDATE service_extras SET provider = 'Contabo', price = 2.43, period = 'MONTH' WHERE code = 'DOMAIN';

-- The database: looked after on the client's own server, or at Neon. Neon bills by use, so its prices are $0.35 for
-- each GB plus the 190 compute hours ($0.106) of its own example of a small app with paying users. 1 GB is its free plan.
UPDATE service_extras SET choice = 'DATABASE' WHERE code = 'DATABASE';
INSERT INTO service_extras (code, position, period, price, currency, provider, choice) VALUES
    ('NEON_1',   5, 'MONTH', 0,     'USD', 'Neon', 'DATABASE'),
    ('NEON_5',   5, 'MONTH', 21.89, 'USD', 'Neon', 'DATABASE'),
    ('NEON_10',  5, 'MONTH', 23.64, 'USD', 'Neon', 'DATABASE'),
    ('NEON_50',  5, 'MONTH', 37.64, 'USD', 'Neon', 'DATABASE'),
    ('NEON_100', 5, 'MONTH', 55.14, 'USD', 'Neon', 'DATABASE');
