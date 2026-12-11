CREATE TABLE source_record (
    id uuid PRIMARY KEY,
    dataset_type text NOT NULL,
    natural_key text NOT NULL,
    record_values text NOT NULL,
    content_hash text NOT NULL,
    source_order integer NOT NULL,
    present_in_latest boolean NOT NULL,
    first_file_id uuid NOT NULL REFERENCES import_file (id),
    first_row_number integer NOT NULL,
    last_file_id uuid NOT NULL REFERENCES import_file (id),
    last_row_number integer NOT NULL,
    created_at timestamptz NOT NULL,
    updated_at timestamptz NOT NULL,
    version bigint NOT NULL,
    CONSTRAINT source_record_natural_key_uk UNIQUE (dataset_type, natural_key)
);

CREATE INDEX source_record_present_idx ON source_record (dataset_type, present_in_latest);

CREATE TABLE source_record_row (
    id uuid PRIMARY KEY,
    file_id uuid NOT NULL REFERENCES import_file (id),
    row_number integer NOT NULL,
    record_id uuid NOT NULL REFERENCES source_record (id),
    outcome text NOT NULL CHECK (outcome IN ('CREATED', 'UPDATED', 'UNCHANGED')),
    CONSTRAINT source_record_row_uk UNIQUE (file_id, row_number)
);

CREATE INDEX source_record_row_record_idx ON source_record_row (record_id);

ALTER TABLE learning_activity ADD COLUMN request_id text;
