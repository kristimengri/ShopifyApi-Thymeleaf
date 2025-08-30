CREATE TABLE products (
                          id BIGSERIAL PRIMARY KEY,
                          shopify_id BIGINT,
                          title VARCHAR(500),
                          price DECIMAL(10, 2),
                          description TEXT,
                          image_url VARCHAR(1000),
                          created_at TIMESTAMP,
                          variants TEXT
);