-- 1. Donations table
CREATE TABLE donations (
    donation_id BIGINT PRIMARY KEY AUTO_INCREMENT,
    donor_id BIGINT NOT NULL,
    ngo_id BIGINT NOT NULL,
    donation_type VARCHAR(30) NOT NULL,
    amount DECIMAL(12,2),
    status VARCHAR(30) NOT NULL,
    created_at DATETIME NOT NULL
);

-- 2. Donation Items table
CREATE TABLE donation_items (
    item_id BIGINT PRIMARY KEY AUTO_INCREMENT,
    donation_id BIGINT NOT NULL,
    item_name VARCHAR(150) NOT NULL,
    quantity INT NOT NULL,
    unit VARCHAR(30) NOT NULL,
    description VARCHAR(500),

    CONSTRAINT fk_donation_items_donation
        FOREIGN KEY (donation_id)
        REFERENCES donations(donation_id)
);

-- 3. Payments table
CREATE TABLE payments (
    payment_id BIGINT PRIMARY KEY AUTO_INCREMENT,
    donation_id BIGINT NOT NULL UNIQUE,
    amount DECIMAL(12,2) NOT NULL,
    razorpay_order_id VARCHAR(255) UNIQUE,
    razorpay_payment_id VARCHAR(255) UNIQUE,
    payment_status VARCHAR(30) NOT NULL,
    created_at DATETIME,
    paid_at DATETIME,

    CONSTRAINT fk_payments_donation
        FOREIGN KEY (donation_id)
        REFERENCES donations(donation_id)
);

-- 4. Donation Status History table
CREATE TABLE donation_status_history (
    history_id BIGINT PRIMARY KEY AUTO_INCREMENT,
    donation_id BIGINT NOT NULL,
    old_status VARCHAR(30),
    new_status VARCHAR(30) NOT NULL,
    changed_at DATETIME NOT NULL,

    CONSTRAINT fk_status_history_donation
        FOREIGN KEY (donation_id)
        REFERENCES donations(donation_id)
);