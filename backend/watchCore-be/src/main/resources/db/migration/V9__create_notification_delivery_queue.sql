ALTER TABLE notification_logs
    ADD COLUMN IF NOT EXISTS attempt_count INTEGER,
    ADD COLUMN IF NOT EXISTS max_attempts INTEGER,
    ADD COLUMN IF NOT EXISTS next_attempt_at TIMESTAMP,
    ADD COLUMN IF NOT EXISTS last_attempt_at TIMESTAMP,
    ADD COLUMN IF NOT EXISTS deduplication_key VARCHAR(255),
    ADD COLUMN IF NOT EXISTS created_at TIMESTAMP;

UPDATE notification_logs
SET attempt_count = COALESCE(attempt_count, CASE WHEN status IN ('SENT', 'FAILED') THEN 1 ELSE 0 END),
    max_attempts = COALESCE(max_attempts, 5),
    created_at = COALESCE(created_at, sent_at, CURRENT_TIMESTAMP),
    deduplication_key = COALESCE(deduplication_key, 'legacy:' || id::text);

ALTER TABLE notification_logs
    ALTER COLUMN attempt_count SET NOT NULL,
    ALTER COLUMN max_attempts SET NOT NULL,
    ALTER COLUMN deduplication_key SET NOT NULL,
    ALTER COLUMN created_at SET NOT NULL;

CREATE UNIQUE INDEX IF NOT EXISTS uq_notification_logs_deduplication_key
    ON notification_logs (deduplication_key);

CREATE INDEX IF NOT EXISTS idx_notification_logs_delivery_queue
    ON notification_logs (next_attempt_at, created_at)
    WHERE status IN ('PENDING', 'RETRY_SCHEDULED');

CREATE INDEX IF NOT EXISTS idx_notification_logs_processing_recovery
    ON notification_logs (last_attempt_at)
    WHERE status = 'PROCESSING';

CREATE INDEX IF NOT EXISTS idx_notification_logs_user_timeline
    ON notification_logs (alert_id, created_at DESC);
