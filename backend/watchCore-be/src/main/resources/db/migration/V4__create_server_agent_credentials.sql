CREATE TABLE server_agent_credentials (
    id UUID PRIMARY KEY,
    monitor_id UUID NOT NULL UNIQUE,
    token_hash VARCHAR(64) NOT NULL UNIQUE,
    last_seen_at TIMESTAMP,
    last_status VARCHAR(20),
    created_at TIMESTAMP NOT NULL,
    updated_at TIMESTAMP NOT NULL,
    CONSTRAINT fk_server_agent_credentials_monitor
        FOREIGN KEY (monitor_id)
        REFERENCES monitors (id)
        ON DELETE CASCADE
);

ALTER TABLE server_metrics
    ADD CONSTRAINT uq_server_metrics_monitor_result
    UNIQUE (monitor_result_id);

CREATE INDEX idx_server_agent_credentials_last_seen
    ON server_agent_credentials (last_seen_at);
