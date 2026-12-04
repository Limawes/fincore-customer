UPDATE customers SET email = lower(btrim(email));

ALTER TABLE customers
    ADD CONSTRAINT uk_customer_email UNIQUE (email);

DROP INDEX idx_customer_email;
