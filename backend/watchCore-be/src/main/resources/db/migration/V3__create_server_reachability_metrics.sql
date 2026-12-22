CREATE TABLE server_reachability_metrics (
    id UUID PRIMARY KEY,
    monitor_result_id UUID NOT NULL UNIQUE,
    resolved_ip VARCHAR(45),
    port INTEGER NOT NULL,
    connection_time BIGINT,
    created_at TIMESTAMP NOT NULL,
    CONSTRAINT fk_server_reachability_result
        FOREIGN KEY (monitor_result_id)
        REFERENCES monitor_results (id)
        ON DELETE CASCADE
);

CREATE INDEX idx_server_reachability_created_at
    ON server_reachability_metrics (created_at);
