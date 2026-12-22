CREATE TABLE ssl_metrics (
    id UUID PRIMARY KEY,
    monitor_result_id UUID NOT NULL UNIQUE,
    valid BOOLEAN,
    trusted BOOLEAN,
    hostname_valid BOOLEAN,
    valid_from TIMESTAMP,
    valid_until TIMESTAMP,
    days_remaining BIGINT,
    issuer VARCHAR(1000),
    subject VARCHAR(1000),
    serial_number VARCHAR(200),
    protocol VARCHAR(50),
    cipher_suite VARCHAR(150),
    error_type VARCHAR(100),
    error_message TEXT,
    created_at TIMESTAMP NOT NULL,
    CONSTRAINT fk_ssl_metrics_monitor_result
        FOREIGN KEY (monitor_result_id)
        REFERENCES monitor_results (id)
        ON DELETE CASCADE
);

CREATE INDEX idx_ssl_metrics_valid_until
    ON ssl_metrics (valid_until);
