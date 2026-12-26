-- Browsers that accepted push notifications, one row per browser. The endpoint and keys let anyone
-- send to that browser, so the API never returns them and each user only removes their own.
CREATE TABLE push_subscriptions (
    id UUID PRIMARY KEY,
    user_id UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    endpoint VARCHAR(2048) NOT NULL UNIQUE CHECK (endpoint LIKE 'https://%'),
    p256dh VARCHAR(100) NOT NULL,
    auth_secret VARCHAR(50) NOT NULL,
    created_at TIMESTAMPTZ NOT NULL,
    last_success_at TIMESTAMPTZ
);
CREATE INDEX idx_push_subscriptions_user ON push_subscriptions(user_id, created_at);

-- Return reminders already sent, so each one goes out once even when the job runs every hour or on
-- several servers. A new return date (an extension) gets its own reminders.
CREATE TABLE rental_reminders_sent (
    kind VARCHAR(20) NOT NULL CHECK (kind IN ('DUE_TODAY', 'DUE_TOMORROW', 'OVERDUE')),
    rental_item_id UUID NOT NULL REFERENCES rental_items(id) ON DELETE CASCADE,
    reference_date DATE NOT NULL,
    sent_at TIMESTAMPTZ NOT NULL,
    PRIMARY KEY (kind, rental_item_id, reference_date)
);
