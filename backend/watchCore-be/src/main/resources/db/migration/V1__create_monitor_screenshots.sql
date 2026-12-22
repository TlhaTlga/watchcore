CREATE TABLE monitor_screenshots (
    id UUID PRIMARY KEY,
    monitor_result_id UUID NOT NULL UNIQUE,
    status VARCHAR(20) NOT NULL,
    storage_key VARCHAR(500),
    content_type VARCHAR(100),
    error_message TEXT,
    captured_at TIMESTAMP,
    created_at TIMESTAMP NOT NULL,
    updated_at TIMESTAMP NOT NULL,
    CONSTRAINT fk_monitor_screenshots_result
        FOREIGN KEY (monitor_result_id)
        REFERENCES monitor_results (id)
        ON DELETE CASCADE
);

CREATE INDEX idx_monitor_screenshots_created_at
    ON monitor_screenshots (created_at);
