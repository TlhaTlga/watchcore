ALTER TABLE ai_analysis
    ADD COLUMN IF NOT EXISTS status VARCHAR(20);

ALTER TABLE ai_analysis
    ADD COLUMN IF NOT EXISTS error_message TEXT;

ALTER TABLE ai_analysis
    ADD COLUMN IF NOT EXISTS updated_at TIMESTAMP;

UPDATE ai_analysis
SET status = 'READY'
WHERE status IS NULL;

UPDATE ai_analysis
SET created_at = CURRENT_TIMESTAMP
WHERE created_at IS NULL;

UPDATE ai_analysis
SET updated_at = COALESCE(created_at, CURRENT_TIMESTAMP)
WHERE updated_at IS NULL;

ALTER TABLE ai_analysis
    ALTER COLUMN status SET NOT NULL;

ALTER TABLE ai_analysis
    ALTER COLUMN created_at SET NOT NULL;

ALTER TABLE ai_analysis
    ALTER COLUMN updated_at SET NOT NULL;

CREATE UNIQUE INDEX IF NOT EXISTS uq_ai_analysis_monitor_result
    ON ai_analysis (monitor_result_id);

ALTER TABLE ai_analysis
    DROP CONSTRAINT IF EXISTS ai_analysis_monitor_result_id_fkey;

ALTER TABLE ai_analysis
    ADD CONSTRAINT fk_ai_analysis_monitor_result
        FOREIGN KEY (monitor_result_id)
        REFERENCES monitor_results (id)
        ON DELETE CASCADE;
