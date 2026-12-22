CREATE TABLE monitor_incidents (
    id UUID PRIMARY KEY,
    monitor_id UUID NOT NULL,
    opening_result_id UUID NOT NULL,
    latest_result_id UUID NOT NULL,
    incident_type VARCHAR(30) NOT NULL,
    severity VARCHAR(30) NOT NULL,
    status VARCHAR(20) NOT NULL,
    opening_correlation_key VARCHAR(64) NOT NULL,
    latest_correlation_key VARCHAR(64) NOT NULL,
    opening_fingerprint_hash VARCHAR(64) NOT NULL,
    latest_fingerprint_hash VARCHAR(64) NOT NULL,
    occurrence_count INTEGER NOT NULL,
    summary VARCHAR(500) NOT NULL,
    reasons JSONB NOT NULL,
    acknowledged BOOLEAN NOT NULL,
    acknowledged_at TIMESTAMP,
    started_at TIMESTAMP NOT NULL,
    last_seen_at TIMESTAMP NOT NULL,
    resolved_at TIMESTAMP,
    created_at TIMESTAMP NOT NULL,
    updated_at TIMESTAMP NOT NULL,
    CONSTRAINT fk_monitor_incidents_monitor
        FOREIGN KEY (monitor_id)
        REFERENCES monitors (id)
        ON DELETE CASCADE,
    CONSTRAINT fk_monitor_incidents_opening_result
        FOREIGN KEY (opening_result_id)
        REFERENCES monitor_results (id),
    CONSTRAINT fk_monitor_incidents_latest_result
        FOREIGN KEY (latest_result_id)
        REFERENCES monitor_results (id)
);

CREATE UNIQUE INDEX uq_monitor_incidents_one_open
    ON monitor_incidents (monitor_id)
    WHERE status = 'OPEN';

CREATE INDEX idx_monitor_incidents_user_timeline
    ON monitor_incidents (monitor_id, started_at DESC);

CREATE INDEX idx_monitor_incidents_signature
    ON monitor_incidents (opening_correlation_key, started_at DESC);

CREATE TABLE incident_events (
    id UUID PRIMARY KEY,
    incident_id UUID NOT NULL,
    monitor_result_id UUID NOT NULL UNIQUE,
    event_type VARCHAR(20) NOT NULL,
    observed_status VARCHAR(20) NOT NULL,
    fingerprint_hash VARCHAR(64) NOT NULL,
    correlation_key VARCHAR(64) NOT NULL,
    anomaly_score DOUBLE PRECISION NOT NULL,
    reasons JSONB NOT NULL,
    observed_at TIMESTAMP NOT NULL,
    CONSTRAINT fk_incident_events_incident
        FOREIGN KEY (incident_id)
        REFERENCES monitor_incidents (id)
        ON DELETE CASCADE,
    CONSTRAINT fk_incident_events_result
        FOREIGN KEY (monitor_result_id)
        REFERENCES monitor_results (id)
        ON DELETE CASCADE
);

CREATE INDEX idx_incident_events_timeline
    ON incident_events (incident_id, observed_at);
