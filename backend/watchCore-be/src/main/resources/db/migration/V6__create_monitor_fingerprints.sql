CREATE TABLE monitor_fingerprints (
    id UUID PRIMARY KEY,
    monitor_result_id UUID NOT NULL UNIQUE,
    fingerprint_hash VARCHAR(64) NOT NULL,
    baseline_ready BOOLEAN NOT NULL,
    baseline_sample_size INTEGER NOT NULL,
    anomaly_score DOUBLE PRECISION NOT NULL,
    anomalous BOOLEAN NOT NULL,
    features JSONB NOT NULL,
    baseline_medians JSONB NOT NULL,
    deviation_scores JSONB NOT NULL,
    reasons JSONB NOT NULL,
    created_at TIMESTAMP NOT NULL,
    CONSTRAINT fk_monitor_fingerprints_result
        FOREIGN KEY (monitor_result_id)
        REFERENCES monitor_results (id)
        ON DELETE CASCADE
);

CREATE INDEX idx_monitor_fingerprints_anomalous
    ON monitor_fingerprints (anomalous, created_at);

CREATE INDEX idx_monitor_fingerprints_hash
    ON monitor_fingerprints (fingerprint_hash);
