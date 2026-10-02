-- V25: snapshot customer info directly on orders for admin screens and historical compatibility

ALTER TABLE orders
    ADD COLUMN customer_full_name VARCHAR(200) NULL,
    ADD COLUMN customer_email VARCHAR(255) NULL,
    ADD COLUMN customer_phone VARCHAR(50) NULL,
    ADD COLUMN customer_address TEXT NULL,
    ADD COLUMN customer_city VARCHAR(100) NULL;

UPDATE orders o
LEFT JOIN clients c ON c.id = o.client_id
SET
    o.customer_full_name = COALESCE(NULLIF(TRIM(CONCAT_WS(' ', o.delivery_first_name, o.delivery_last_name)), ''),
        CONCAT_WS(' ', c.first_name, c.last_name)),
    o.customer_phone = COALESCE(NULLIF(o.delivery_phone, ''), c.phone),
    o.customer_address = COALESCE(o.delivery_address, NULL),
    o.customer_city = COALESCE(NULLIF(o.delivery_city, ''), NULL),
    o.customer_email = c.email
WHERE o.customer_full_name IS NULL
   OR o.customer_phone IS NULL
   OR o.customer_address IS NULL
   OR o.customer_city IS NULL
   OR o.customer_email IS NULL;
