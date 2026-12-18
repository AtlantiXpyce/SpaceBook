CREATE INDEX idx_bookings_user           ON bookings (user_id, start_at DESC);
CREATE INDEX idx_bookings_pending_expiry ON bookings (expires_at) WHERE status = 'PENDING';
CREATE INDEX idx_bookings_reminders      ON bookings (start_at) WHERE status = 'CONFIRMED' AND reminder_sent = FALSE;
CREATE INDEX idx_blocks_resource         ON schedule_blocks (resource_id, start_at);