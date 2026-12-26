-- The transactional outbox (Lesson 15).
-- An event is saved here IN THE SAME TRANSACTION as the order. A scheduled job sends it to Kafka later.
CREATE TABLE outbox_events
(
    id         BIGINT       NOT NULL AUTO_INCREMENT,
    topic      VARCHAR(100) NOT NULL,           -- where it goes, e.g. 'order-created'
    event_key  VARCHAR(100) NOT NULL,           -- Kafka key: the order id, so one order's events stay in order
    payload    TEXT         NOT NULL,           -- the event as JSON
    created_at DATETIME(6)  NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    sent_at    DATETIME(6)  NULL,               -- NULL = not sent yet
    PRIMARY KEY (id),
    KEY idx_outbox_unsent (sent_at, id)
);