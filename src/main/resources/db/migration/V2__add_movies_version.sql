-- Optimistic locking: Hibernate increments it on every update and rejects stale writes
ALTER TABLE movies ADD COLUMN version BIGINT NOT NULL DEFAULT 0;
