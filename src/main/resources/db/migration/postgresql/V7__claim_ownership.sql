ALTER TABLE import_batch ADD COLUMN claim_token uuid;
ALTER TABLE import_batch ADD COLUMN claimed_at timestamptz;
ALTER TABLE import_batch ADD COLUMN claim_attempts integer NOT NULL DEFAULT 0;
