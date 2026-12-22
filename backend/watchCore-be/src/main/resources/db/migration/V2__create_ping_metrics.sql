CREATE TABLE ping_metrics (
    id UUID PRIMARY KEY,
    monitor_result_id UUID NOT NULL UNIQUE,
    resolved_ip VARCHAR(45),
    packets_sent INTEGER,
    packets_received INTEGER,
    packet_loss_percent DOUBLE PRECISION,
    min_rtt DOUBLE PRECISION,
    avg_rtt DOUBLE PRECISION,
    max_rtt DOUBLE PRECISION,
    jitter DOUBLE PRECISION,
    created_at TIMESTAMP NOT NULL,
    CONSTRAINT fk_ping_metrics_result
        FOREIGN KEY (monitor_result_id)
        REFERENCES monitor_results (id)
        ON DELETE CASCADE
);

CREATE INDEX idx_ping_metrics_created_at
    ON ping_metrics (created_at);
