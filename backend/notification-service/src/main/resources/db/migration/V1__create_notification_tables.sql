-- notification_db: a log of every email/SMS we sent, so we can show "we emailed you" and never send twice.

CREATE TABLE notifications (
                               id          BIGINT       NOT NULL AUTO_INCREMENT,
                               user_id     BIGINT       NOT NULL,               -- lives in auth_db / user_db
                               channel     VARCHAR(10)  NOT NULL,               -- EMAIL or SMS
                               template    VARCHAR(50)  NOT NULL,               -- "order-confirmed", "password-reset"
                               recipient   VARCHAR(200) NOT NULL,               -- the email address or phone number used
                               event_id    VARCHAR(100) NOT NULL,               -- the event that caused it (Lesson 15): same event = no second email
                               status      VARCHAR(10)  NOT NULL DEFAULT 'PENDING',
                               sent_at     DATETIME(6)  NULL,
                               created_at  DATETIME(6)  NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
                               PRIMARY KEY (id),
                               UNIQUE KEY uk_notifications_event_template (event_id, template),
                               KEY idx_notifications_user (user_id, created_at),
                               CONSTRAINT ck_notifications_channel CHECK (channel IN ('EMAIL', 'SMS')),
                               CONSTRAINT ck_notifications_status CHECK (status IN ('PENDING', 'SENT', 'FAILED'))
);