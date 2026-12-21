CREATE TABLE resource_requests (
    request_id BIGINT AUTO_INCREMENT PRIMARY KEY,
    ngo_id BIGINT NOT NULL,
    item VARCHAR(120) NOT NULL,
    unit VARCHAR(30) NOT NULL,
    urgency VARCHAR(10) NOT NULL,
    quantity INT NOT NULL,
    reserved INT NOT NULL DEFAULT 0,
    received INT NOT NULL DEFAULT 0,
    distributed INT NOT NULL DEFAULT 0,
    expires_at TIMESTAMP(6) NOT NULL,
    closed BOOLEAN NOT NULL DEFAULT FALSE,
    CONSTRAINT fk_needs_ngo FOREIGN KEY (ngo_id) REFERENCES ngos(ngo_id),
    CHECK (quantity > 0 AND reserved >= 0 AND received >= distributed AND distributed >= 0
           AND received + reserved <= quantity)
);

CREATE TABLE reservations (
    request_id BIGINT NOT NULL,
    allocation_id BIGINT NOT NULL,
    quantity INT NOT NULL,
    actual_quantity INT,
    PRIMARY KEY (request_id, allocation_id),
    CONSTRAINT fk_reservation_request FOREIGN KEY (request_id) REFERENCES resource_requests(request_id),
    CHECK (quantity > 0 AND (actual_quantity IS NULL OR actual_quantity BETWEEN 0 AND quantity))
);

CREATE TABLE confirmed_payments (
    payment_id VARCHAR(100) CHARACTER SET ascii COLLATE ascii_bin PRIMARY KEY,
    ngo_id BIGINT NOT NULL,
    amount_paise BIGINT NOT NULL,
    used_paise BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT fk_payment_ngo FOREIGN KEY (ngo_id) REFERENCES ngos(ngo_id),
    CHECK (amount_paise > 0 AND used_paise BETWEEN 0 AND amount_paise)
);

CREATE TABLE distribution_records (
    record_id BIGINT AUTO_INCREMENT PRIMARY KEY,
    ngo_id BIGINT NOT NULL,
    reference_id VARCHAR(80) NOT NULL,
    request_id BIGINT,
    quantity INT,
    payment_id VARCHAR(100) CHARACTER SET ascii COLLATE ascii_bin,
    amount_paise BIGINT,
    description VARCHAR(1000) NOT NULL,
    recorded_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    UNIQUE (ngo_id, reference_id),
    FOREIGN KEY (ngo_id) REFERENCES ngos(ngo_id),
    FOREIGN KEY (request_id) REFERENCES resource_requests(request_id),
    FOREIGN KEY (payment_id) REFERENCES confirmed_payments(payment_id),
    CHECK ((request_id IS NOT NULL AND quantity IS NOT NULL AND quantity > 0
            AND payment_id IS NULL AND amount_paise IS NULL)
        OR (payment_id IS NOT NULL AND amount_paise IS NOT NULL AND amount_paise > 0
            AND request_id IS NULL AND quantity IS NULL))
);
