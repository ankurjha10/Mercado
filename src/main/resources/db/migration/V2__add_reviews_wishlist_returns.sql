-- Add tables introduced after initial schema baseline (return_requests, product_reviews, wishlist_items)

CREATE TABLE IF NOT EXISTS return_requests (
    return_id UUID PRIMARY KEY,
    order_id UUID NOT NULL,
    user_id UUID NOT NULL,
    reason VARCHAR(1000) NOT NULL,
    status VARCHAR(255) NOT NULL,
    decision_note VARCHAR(1000),
    requested_at TIMESTAMP(6) WITHOUT TIME ZONE,
    processed_at TIMESTAMP(6) WITHOUT TIME ZONE,
    CONSTRAINT uk_return_requests_order UNIQUE (order_id),
    CONSTRAINT fk_return_requests_order FOREIGN KEY (order_id) REFERENCES orders(order_id),
    CONSTRAINT fk_return_requests_user FOREIGN KEY (user_id) REFERENCES users(user_id),
    CONSTRAINT chk_return_requests_status CHECK (status IN ('PENDING', 'APPROVED', 'REJECTED', 'REFUNDED'))
);

CREATE TABLE IF NOT EXISTS product_reviews (
    review_id UUID PRIMARY KEY,
    product_id UUID NOT NULL,
    user_id UUID NOT NULL,
    rating INTEGER NOT NULL,
    title VARCHAR(200),
    comment VARCHAR(2000) NOT NULL,
    created_at TIMESTAMP(6) WITHOUT TIME ZONE,
    updated_at TIMESTAMP(6) WITHOUT TIME ZONE,
    CONSTRAINT uk_review_product_user UNIQUE (product_id, user_id),
    CONSTRAINT fk_product_reviews_product FOREIGN KEY (product_id) REFERENCES products(id),
    CONSTRAINT fk_product_reviews_user FOREIGN KEY (user_id) REFERENCES users(user_id),
    CONSTRAINT chk_product_reviews_rating CHECK (rating >= 1 AND rating <= 5)
);

CREATE TABLE IF NOT EXISTS wishlist_items (
    wishlist_item_id UUID PRIMARY KEY,
    user_id UUID NOT NULL,
    product_id UUID NOT NULL,
    added_at TIMESTAMP(6) WITHOUT TIME ZONE,
    CONSTRAINT uk_wishlist_user_product UNIQUE (user_id, product_id),
    CONSTRAINT fk_wishlist_items_user FOREIGN KEY (user_id) REFERENCES users(user_id),
    CONSTRAINT fk_wishlist_items_product FOREIGN KEY (product_id) REFERENCES products(id)
);

CREATE INDEX IF NOT EXISTS idx_return_requests_user_id ON return_requests(user_id);
CREATE INDEX IF NOT EXISTS idx_return_requests_status ON return_requests(status);
CREATE INDEX IF NOT EXISTS idx_product_reviews_product_id ON product_reviews(product_id);
CREATE INDEX IF NOT EXISTS idx_product_reviews_user_id ON product_reviews(user_id);
CREATE INDEX IF NOT EXISTS idx_wishlist_items_user_id ON wishlist_items(user_id);
CREATE INDEX IF NOT EXISTS idx_wishlist_items_product_id ON wishlist_items(product_id);
