-- Initial migration companion file.
-- Apply table DDL from docs/backend/schema.sql, then create indexes below.

CREATE INDEX idx_users_email ON users(email);
CREATE INDEX idx_sessions_user ON sessions(user_id);
CREATE INDEX idx_sessions_refresh_expiry ON sessions(refresh_expires_at_epoch_ms);
CREATE INDEX idx_verification_user ON verification_codes(user_id);
CREATE INDEX idx_verification_expiry ON verification_codes(expires_at_epoch_ms);
CREATE INDEX idx_events_user ON analytics_events(user_id);
CREATE INDEX idx_events_session ON analytics_events(session_id);
CREATE INDEX idx_events_name_time ON analytics_events(event_name, timestamp_epoch_ms);
CREATE INDEX idx_content_sync_revision ON content_sync_events(revision);
