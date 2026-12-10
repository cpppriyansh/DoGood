ALTER TABLE users
    RENAME COLUMN id TO user_id,
    ADD COLUMN phone VARCHAR(30),
    ADD COLUMN status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE';

CREATE TABLE addresses (
    address_id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT NOT NULL,
    street VARCHAR(255) NOT NULL,
    city VARCHAR(100) NOT NULL,
    state VARCHAR(100) NOT NULL,
    pincode VARCHAR(12) NOT NULL,
    latitude DECIMAL(9, 6),
    longitude DECIMAL(9, 6),
    CONSTRAINT uq_addresses_user_id UNIQUE (user_id),
    CONSTRAINT fk_addresses_user FOREIGN KEY (user_id) REFERENCES users (user_id)
);
