-- Platform-agnostic relational schema for production auth/session/content revisions/events.

CREATE TABLE users (
  id TEXT PRIMARY KEY,
  email TEXT NOT NULL UNIQUE,
  password_hash TEXT NOT NULL,
  password_salt TEXT NOT NULL,
  password_iterations INTEGER NOT NULL,
  first_name TEXT,
  last_name TEXT,
  birth_date TEXT,
  display_name TEXT NOT NULL,
  email_verified INTEGER NOT NULL DEFAULT 0,
  created_at_epoch_ms INTEGER NOT NULL,
  updated_at_epoch_ms INTEGER NOT NULL
);

CREATE TABLE verification_codes (
  id TEXT PRIMARY KEY,
  user_id TEXT NOT NULL,
  code_hash TEXT NOT NULL,
  code_salt TEXT NOT NULL,
  expires_at_epoch_ms INTEGER NOT NULL,
  consumed_at_epoch_ms INTEGER,
  created_at_epoch_ms INTEGER NOT NULL,
  FOREIGN KEY(user_id) REFERENCES users(id)
);

CREATE TABLE sessions (
  id TEXT PRIMARY KEY,
  user_id TEXT NOT NULL,
  refresh_token_hash TEXT NOT NULL,
  refresh_token_salt TEXT NOT NULL,
  access_expires_at_epoch_ms INTEGER NOT NULL,
  refresh_expires_at_epoch_ms INTEGER NOT NULL,
  revoked_at_epoch_ms INTEGER,
  device_fingerprint TEXT,
  created_at_epoch_ms INTEGER NOT NULL,
  updated_at_epoch_ms INTEGER NOT NULL,
  FOREIGN KEY(user_id) REFERENCES users(id)
);

CREATE TABLE content_revisions (
  revision INTEGER PRIMARY KEY,
  published_at_epoch_ms INTEGER NOT NULL,
  published_by TEXT NOT NULL,
  notes TEXT
);

CREATE TABLE content_sync_events (
  id TEXT PRIMARY KEY,
  user_id TEXT,
  revision INTEGER NOT NULL,
  synced_at_epoch_ms INTEGER NOT NULL,
  status TEXT NOT NULL,
  FOREIGN KEY(user_id) REFERENCES users(id),
  FOREIGN KEY(revision) REFERENCES content_revisions(revision)
);

CREATE TABLE analytics_events (
  id TEXT PRIMARY KEY,
  user_id TEXT,
  session_id TEXT,
  event_name TEXT NOT NULL,
  timestamp_epoch_ms INTEGER NOT NULL,
  attributes_json TEXT NOT NULL,
  environment TEXT NOT NULL,
  FOREIGN KEY(user_id) REFERENCES users(id),
  FOREIGN KEY(session_id) REFERENCES sessions(id)
);
