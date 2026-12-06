-- cart_db: a cart per logged-in user. The storefront's localStorage cart (Lesson 9) moves here in Lesson 25.

CREATE TABLE carts
(
    id         BIGINT NOT NULL AUTO_INCREMENT,
    user_id    BIGINT NOT NULL,        -- lives in auth_db / user_db
    created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
    PRIMARY KEY (id),
    UNIQUE KEY uk_carts_user (user_id) -- one cart per user
);

CREATE TABLE cart_items
(
    cart_id    BIGINT NOT NULL,
    product_id BIGINT NOT NULL,                                                                  -- lives in product_db: no foreign key
    quantity   INT    NOT NULL,
    added_at   DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    PRIMARY KEY (cart_id, product_id),
    CONSTRAINT fk_cart_items_cart FOREIGN KEY (cart_id) REFERENCES carts (id) ON DELETE CASCADE, -- same database: allowed
    CONSTRAINT ck_cart_items_qty CHECK (quantity BETWEEN 1 AND 10)
);