ALTER TABLE orders
    ADD CONSTRAINT chk_orders_total CHECK (total >= 0),
    ADD CONSTRAINT chk_orders_payment_method CHECK (payment_method IN ('PIX', 'CREDIT_CARD', 'DEBIT_CARD', 'CASH'));

ALTER TABLE order_items
    ADD CONSTRAINT chk_order_items_unit_price CHECK (unit_price >= 0),
    ADD CONSTRAINT chk_order_items_subtotal CHECK (subtotal >= 0);

ALTER TABLE users
    ADD CONSTRAINT chk_users_role CHECK (role IN ('ADMIN', 'CLIENT'));
