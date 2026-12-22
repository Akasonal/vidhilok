-- Vidhilok logs database: audit trail, notifications sent, daily metrics.
-- Rows older than a year are archived to the backup and removed (keeps the database small).

CREATE TABLE audit_log (
  id         TEXT PRIMARY KEY,
  actor_id   TEXT NOT NULL,          -- user or admin who acted ('system' for scheduled jobs)
  action     TEXT NOT NULL,          -- e.g. 'booking.assign', 'payment.confirm', 'panditji.verify'
  target     TEXT,                   -- id of the thing acted on
  data       TEXT NOT NULL DEFAULT '{}' CHECK (json_valid(data)),  -- no secrets, no full phone/address
  at         INTEGER NOT NULL
);
CREATE INDEX idx_audit_target ON audit_log (target, at);
CREATE INDEX idx_audit_actor ON audit_log (actor_id, at);
CREATE INDEX idx_audit_at ON audit_log (at);

CREATE TABLE notifications_log (
  id         TEXT PRIMARY KEY,
  user_id    TEXT NOT NULL,
  kind       TEXT NOT NULL,          -- e.g. 'booking.reminder.1d'
  ref_id     TEXT,                   -- booking/consultation id
  status     TEXT NOT NULL CHECK (status IN ('sent', 'failed', 'skipped_optout')),
  at         INTEGER NOT NULL
);
CREATE INDEX idx_notif_user ON notifications_log (user_id, at);
CREATE UNIQUE INDEX idx_notif_once ON notifications_log (user_id, kind, ref_id) WHERE ref_id IS NOT NULL;  -- never send the same reminder twice

CREATE TABLE daily_metrics (
  day     TEXT NOT NULL,             -- 'YYYY-MM-DD' (IST)
  metric  TEXT NOT NULL,             -- e.g. 'signups', 'bookings_completed', 'd1_rows_read'
  value   REAL NOT NULL,
  PRIMARY KEY (day, metric)
);
