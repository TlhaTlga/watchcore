CREATE TABLE users (
    id UUID PRIMARY KEY,
    first_name VARCHAR(100) NOT NULL,
    last_name VARCHAR(100) NOT NULL,
    email VARCHAR(255) NOT NULL UNIQUE,
    password VARCHAR(255) NOT NULL,
    role VARCHAR(30) NOT NULL,
    enabled BOOLEAN NOT NULL,
    email_verified BOOLEAN NOT NULL,
    last_login_at TIMESTAMP,
    created_at TIMESTAMP NOT NULL,
    updated_at TIMESTAMP NOT NULL
);

CREATE TABLE user_settings (
    id UUID PRIMARY KEY,
    user_id UUID NOT NULL UNIQUE,
    email_notifications_enabled BOOLEAN NOT NULL,
    daily_report_enabled BOOLEAN NOT NULL,
    alert_threshold VARCHAR(30) NOT NULL,
    notification_email VARCHAR(255),
    timezone VARCHAR(100) NOT NULL,
    created_at TIMESTAMP NOT NULL,
    updated_at TIMESTAMP NOT NULL,
    CONSTRAINT fk_user_settings_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE
);

CREATE TABLE monitors (
    id UUID PRIMARY KEY,
    user_id UUID NOT NULL,
    name VARCHAR(150) NOT NULL,
    description TEXT,
    monitor_type VARCHAR(30) NOT NULL,
    url VARCHAR(500),
    host VARCHAR(255),
    port INTEGER,
    request_method VARCHAR(10),
    expected_status_code INTEGER,
    timeout INTEGER,
    check_interval INTEGER NOT NULL,
    enabled BOOLEAN,
    status VARCHAR(20),
    last_checked_at TIMESTAMP,
    created_at TIMESTAMP,
    updated_at TIMESTAMP,
    CONSTRAINT fk_monitors_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE
);

CREATE INDEX idx_monitors_user ON monitors (user_id);

CREATE TABLE monitor_results (
    id UUID PRIMARY KEY,
    monitor_id UUID NOT NULL,
    status VARCHAR(20) NOT NULL,
    status_code INTEGER,
    response_time BIGINT,
    response_size BIGINT,
    ssl_valid BOOLEAN,
    ssl_expire_date TIMESTAMP,
    dns_lookup_time BIGINT,
    error_type VARCHAR(100),
    error_message TEXT,
    checked_at TIMESTAMP NOT NULL,
    CONSTRAINT fk_monitor_results_monitor FOREIGN KEY (monitor_id) REFERENCES monitors (id) ON DELETE CASCADE
);

CREATE INDEX idx_monitor_results_monitor_checked ON monitor_results (monitor_id, checked_at DESC);

CREATE TABLE server_metrics (
    id UUID PRIMARY KEY,
    monitor_result_id UUID NOT NULL,
    cpu_usage NUMERIC,
    memory_usage NUMERIC,
    disk_usage NUMERIC,
    network_in BIGINT,
    network_out BIGINT,
    uptime BIGINT,
    load_average NUMERIC,
    process_count INTEGER,
    created_at TIMESTAMP,
    CONSTRAINT fk_server_metrics_result FOREIGN KEY (monitor_result_id) REFERENCES monitor_results (id) ON DELETE CASCADE
);

CREATE TABLE alerts (
    id UUID PRIMARY KEY,
    monitor_id UUID NOT NULL,
    alert_type VARCHAR(50) NOT NULL,
    severity VARCHAR(30) NOT NULL,
    status VARCHAR(30) NOT NULL,
    title VARCHAR(255) NOT NULL,
    message TEXT,
    opened_at TIMESTAMP NOT NULL,
    closed_at TIMESTAMP,
    acknowledged BOOLEAN NOT NULL,
    acknowledged_at TIMESTAMP,
    CONSTRAINT fk_alerts_monitor FOREIGN KEY (monitor_id) REFERENCES monitors (id) ON DELETE CASCADE
);

CREATE INDEX idx_alerts_monitor ON alerts (monitor_id, opened_at DESC);

CREATE TABLE notification_logs (
    id UUID PRIMARY KEY,
    alert_id UUID NOT NULL,
    channel VARCHAR(30) NOT NULL,
    notification_type VARCHAR(30) NOT NULL,
    recipient VARCHAR(255) NOT NULL,
    status VARCHAR(30) NOT NULL,
    error_message TEXT,
    sent_at TIMESTAMP,
    CONSTRAINT fk_notification_logs_alert FOREIGN KEY (alert_id) REFERENCES alerts (id) ON DELETE CASCADE
);

CREATE TABLE ai_analysis (
    id UUID PRIMARY KEY,
    monitor_result_id UUID NOT NULL,
    problem TEXT,
    possible_reason TEXT,
    recommendation TEXT,
    priority VARCHAR(20),
    confidence_score NUMERIC(5, 4),
    ai_model VARCHAR(100),
    created_at TIMESTAMP,
    CONSTRAINT fk_ai_analysis_result FOREIGN KEY (monitor_result_id) REFERENCES monitor_results (id) ON DELETE CASCADE
);
