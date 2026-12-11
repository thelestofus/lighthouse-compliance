CREATE TABLE audit_event (
    id uuid PRIMARY KEY,
    occurred_at timestamptz NOT NULL,
    actor_subject text NOT NULL,
    actor_username text NOT NULL,
    actor_role text NOT NULL,
    action text NOT NULL,
    target_type text NOT NULL,
    target_id text NOT NULL,
    outcome text NOT NULL,
    correlation_id text NOT NULL,
    details text NOT NULL
);

CREATE INDEX audit_event_target_idx ON audit_event (target_type, target_id);
CREATE INDEX audit_event_occurred_idx ON audit_event (occurred_at);

CREATE TABLE import_batch (
    id uuid PRIMARY KEY,
    status text NOT NULL CHECK (status IN ('QUEUED', 'RUNNING', 'COMPLETED', 'FAILED')),
    requested_by_subject text NOT NULL,
    requested_by_username text NOT NULL,
    correlation_id text NOT NULL,
    files_total integer NOT NULL,
    created_at timestamptz NOT NULL,
    started_at timestamptz,
    heartbeat_at timestamptz,
    finished_at timestamptz,
    failure_class text,
    version bigint NOT NULL
);

CREATE INDEX import_batch_status_idx ON import_batch (status, created_at);
CREATE INDEX import_batch_requester_idx ON import_batch (requested_by_subject, created_at);
CREATE INDEX import_batch_created_idx ON import_batch (created_at DESC);

CREATE TABLE import_file (
    id uuid PRIMARY KEY,
    batch_id uuid NOT NULL REFERENCES import_batch (id),
    position integer NOT NULL,
    original_name text NOT NULL,
    size_bytes bigint NOT NULL,
    sha256 text NOT NULL,
    dataset_type text,
    dataset_kind text,
    period_start date,
    period_end date,
    status text NOT NULL CHECK (status IN ('PENDING', 'PROCESSED', 'REJECTED')),
    rows_read integer NOT NULL,
    records_created integer NOT NULL,
    records_updated integer NOT NULL,
    records_unchanged integer NOT NULL,
    rows_rejected integer NOT NULL,
    rows_with_warnings integer NOT NULL,
    processed_at timestamptz,
    CONSTRAINT import_file_position_uk UNIQUE (batch_id, position)
);

CREATE TABLE import_file_content (
    file_id uuid PRIMARY KEY REFERENCES import_file (id),
    content bytea NOT NULL
);

CREATE SEQUENCE import_diagnostic_seq INCREMENT BY 50;

CREATE TABLE import_diagnostic (
    id bigint PRIMARY KEY,
    file_id uuid NOT NULL REFERENCES import_file (id),
    row_number integer,
    severity text NOT NULL CHECK (severity IN ('ERROR', 'WARNING', 'INFO')),
    code text NOT NULL,
    column_name text,
    raw_value text,
    outcome text,
    detail text NOT NULL
);

CREATE INDEX import_diagnostic_file_idx ON import_diagnostic (file_id, severity, row_number);

CREATE TABLE learning_activity (
    id uuid PRIMARY KEY,
    provider text NOT NULL,
    natural_key text NOT NULL,
    source_person_ref text,
    source_email text,
    content_id text NOT NULL,
    content_name text,
    content_type text,
    grouping_code text,
    session_label text,
    registration_start date,
    registration_end date,
    started_on date,
    last_activity_on date,
    completed boolean NOT NULL,
    completed_on date,
    progress_percent numeric(12, 6),
    observed_hours numeric(14, 6),
    estimated_hours numeric(14, 6),
    activity_date date,
    source_period_start date,
    source_period_end date,
    source_values text NOT NULL,
    content_hash text NOT NULL,
    identity_status text NOT NULL,
    first_file_id uuid NOT NULL REFERENCES import_file (id),
    first_row_number integer NOT NULL,
    last_file_id uuid NOT NULL REFERENCES import_file (id),
    last_row_number integer NOT NULL,
    created_at timestamptz NOT NULL,
    updated_at timestamptz NOT NULL,
    version bigint NOT NULL,
    CONSTRAINT learning_activity_natural_key_uk UNIQUE (provider, natural_key)
);

CREATE INDEX learning_activity_email_idx ON learning_activity (source_email);
CREATE INDEX learning_activity_provider_idx ON learning_activity (provider, natural_key);

CREATE TABLE learning_activity_source_row (
    id uuid PRIMARY KEY,
    file_id uuid NOT NULL REFERENCES import_file (id),
    row_number integer NOT NULL,
    activity_id uuid NOT NULL REFERENCES learning_activity (id),
    outcome text NOT NULL CHECK (outcome IN ('CREATED', 'UPDATED', 'UNCHANGED')),
    CONSTRAINT learning_activity_source_row_uk UNIQUE (file_id, row_number)
);

CREATE INDEX learning_activity_source_row_activity_idx ON learning_activity_source_row (activity_id);

CREATE TABLE process_lock (
    name text PRIMARY KEY
);

INSERT INTO process_lock (name) VALUES ('import-admission'), ('import-claim');
