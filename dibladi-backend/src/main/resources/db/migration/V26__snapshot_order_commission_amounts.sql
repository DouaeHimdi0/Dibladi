-- Snapshot historical and future commission terms on each order.
ALTER TABLE orders
    ADD COLUMN commission_rate DECIMAL(5,4) NULL,
    ADD COLUMN commission_amount DECIMAL(12,2) NULL,
    ADD COLUMN vendor_amount DECIMAL(12,2) NULL;

-- Historical commissions used 5% of the product subtotal; delivery was excluded.
-- Preserve an already stored commission amount, and derive only missing/zero legacy amounts.
UPDATE orders o
LEFT JOIN (
    SELECT order_id, ROUND(SUM(total_price), 2) AS product_subtotal
    FROM order_items
    GROUP BY order_id
) items_total ON items_total.order_id = o.id
SET o.commission_rate = 0.0500,
    o.commission_amount = CASE
        WHEN o.commission IS NOT NULL AND o.commission <> 0 THEN ROUND(o.commission, 2)
        ELSE ROUND(COALESCE(items_total.product_subtotal, 0) * 0.0500, 2)
    END,
    o.vendor_amount = ROUND(
        COALESCE(items_total.product_subtotal, 0) - CASE
            WHEN o.commission IS NOT NULL AND o.commission <> 0 THEN ROUND(o.commission, 2)
            ELSE ROUND(COALESCE(items_total.product_subtotal, 0) * 0.0500, 2)
        END,
        2
    );

-- Keep the original commission field in sync for clients not yet using the snapshots.
UPDATE orders
SET commission = commission_amount;
