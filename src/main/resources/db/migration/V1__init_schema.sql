CREATE TABLE IF NOT EXISTS users (
    user_id UUID PRIMARY KEY,
    name VARCHAR(255),
    username VARCHAR(255) NOT NULL UNIQUE,
    password VARCHAR(255),
    email VARCHAR(255) NOT NULL UNIQUE,
    phone_number VARCHAR(255) NOT NULL UNIQUE,
    role VARCHAR(255),
    is_active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMP,
    updated_at TIMESTAMP
);

CREATE TABLE IF NOT EXISTS seller_profile (
    seller_id UUID PRIMARY KEY,
    user_id UUID NOT NULL UNIQUE REFERENCES users(user_id),
    store_name VARCHAR(255) UNIQUE,
    store_description VARCHAR(255),
    store_logo_url VARCHAR(255),
    gst_number VARCHAR(255) UNIQUE,
    is_verified BOOLEAN NOT NULL DEFAULT FALSE,
    phone_number VARCHAR(255),
    created_at TIMESTAMP,
    updated_at TIMESTAMP
);

CREATE TABLE IF NOT EXISTS categories (
    category_id UUID PRIMARY KEY,
    category_name VARCHAR(100) NOT NULL UNIQUE,
    category_description VARCHAR(255) NOT NULL
);

CREATE TABLE IF NOT EXISTS products (
    id UUID PRIMARY KEY,
    seller_id UUID NOT NULL REFERENCES seller_profile(seller_id),
    name VARCHAR(255),
    description VARCHAR(255),
    product_category_id UUID NOT NULL REFERENCES categories(category_id),
    stock INTEGER NOT NULL,
    price NUMERIC(38, 2),
    created_at TIMESTAMP WITH TIME ZONE
);

CREATE TABLE IF NOT EXISTS product_images (
    id UUID PRIMARY KEY,
    product_id UUID NOT NULL REFERENCES products(id),
    image_url VARCHAR(255) NOT NULL,
    public_id VARCHAR(255) NOT NULL,
    display_order INTEGER,
    is_primary BOOLEAN
);

CREATE TABLE IF NOT EXISTS address (
    address_id UUID PRIMARY KEY,
    user_id UUID NOT NULL REFERENCES users(user_id),
    full_name VARCHAR(255),
    phone_number VARCHAR(255),
    address_line1 VARCHAR(255),
    address_line2 VARCHAR(255),
    city VARCHAR(255),
    state VARCHAR(255),
    postal_code VARCHAR(255),
    country VARCHAR(255),
    is_default BOOLEAN NOT NULL DEFAULT FALSE,
    created_at TIMESTAMP
);

CREATE TABLE IF NOT EXISTS cart (
    cart_id UUID PRIMARY KEY,
    user_id UUID UNIQUE REFERENCES users(user_id)
);

CREATE TABLE IF NOT EXISTS cart_items (
    cart_item_id UUID PRIMARY KEY,
    cart_id UUID NOT NULL REFERENCES cart(cart_id),
    product_id UUID NOT NULL REFERENCES products(id),
    quantity INTEGER NOT NULL
);

CREATE TABLE IF NOT EXISTS orders (
    order_id UUID PRIMARY KEY,
    user_id UUID NOT NULL REFERENCES users(user_id),
    total_amount NUMERIC(38, 2) NOT NULL,
    order_status VARCHAR(255) NOT NULL,
    address_id UUID NOT NULL REFERENCES address(address_id),
    payment_status VARCHAR(255) NOT NULL,
    placed_at TIMESTAMP
);

CREATE TABLE IF NOT EXISTS order_items (
    order_item_id UUID PRIMARY KEY,
    order_id UUID NOT NULL REFERENCES orders(order_id),
    product_id UUID NOT NULL REFERENCES products(id),
    quantity INTEGER NOT NULL,
    order_status VARCHAR(255),
    seller_id UUID REFERENCES seller_profile(seller_id),
    price_at_purchase NUMERIC(38, 2) NOT NULL
);

CREATE TABLE IF NOT EXISTS return_requests (
    return_id UUID PRIMARY KEY,
    order_id UUID NOT NULL UNIQUE REFERENCES orders(order_id),
    user_id UUID NOT NULL REFERENCES users(user_id),
    reason VARCHAR(1000) NOT NULL,
    status VARCHAR(255) NOT NULL,
    decision_note VARCHAR(1000),
    requested_at TIMESTAMP,
    processed_at TIMESTAMP
);

CREATE TABLE IF NOT EXISTS product_reviews (
    review_id UUID PRIMARY KEY,
    product_id UUID NOT NULL REFERENCES products(id),
    user_id UUID NOT NULL REFERENCES users(user_id),
    rating INTEGER NOT NULL,
    title VARCHAR(200),
    comment VARCHAR(2000) NOT NULL,
    created_at TIMESTAMP,
    updated_at TIMESTAMP,
    CONSTRAINT uk_review_product_user UNIQUE (product_id, user_id)
);

CREATE TABLE IF NOT EXISTS wishlist_items (
    wishlist_item_id UUID PRIMARY KEY,
    user_id UUID NOT NULL REFERENCES users(user_id),
    product_id UUID NOT NULL REFERENCES products(id),
    added_at TIMESTAMP,
    CONSTRAINT uk_wishlist_user_product UNIQUE (user_id, product_id)
);
