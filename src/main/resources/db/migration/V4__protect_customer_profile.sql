ALTER TABLE customers
    ADD COLUMN cpf_hash_scheme VARCHAR(20) NOT NULL DEFAULT 'LEGACY_SHA256',
    ADD CONSTRAINT chk_customer_cpf_hash_scheme
        CHECK (cpf_hash_scheme IN ('HMAC_SHA256', 'LEGACY_SHA256'));

UPDATE customers
SET email = lower(btrim(email));

CREATE UNIQUE INDEX uk_customer_email_normalized ON customers (email);
