CREATE TABLE stored_file (
    key text PRIMARY KEY,
    content bytea NOT NULL,
    content_type text NOT NULL,
    size_bytes bigint NOT NULL,
    sha256 text NOT NULL,
    created_at timestamptz NOT NULL
);

CREATE TABLE ifcam_sync_run (
    id uuid PRIMARY KEY,
    scenario_id uuid NOT NULL REFERENCES scenario (id) ON DELETE CASCADE,
    calculation_run_id uuid,
    reference_date date NOT NULL,
    status text NOT NULL,
    kept integer NOT NULL,
    added integer NOT NULL,
    removed integer NOT NULL,
    modified_records integer NOT NULL,
    field_changes integer NOT NULL,
    exceptions integer NOT NULL,
    quarantined integer NOT NULL,
    directory_sha256 text NOT NULL,
    change_report_sha256 text NOT NULL,
    directory_object_key text NOT NULL,
    change_report_object_key text NOT NULL,
    changes_by_field text NOT NULL,
    causes text NOT NULL,
    normalization text NOT NULL,
    created_by text NOT NULL,
    created_at timestamptz NOT NULL,
    correlation_id text NOT NULL
);

CREATE INDEX ifcam_sync_run_created_idx ON ifcam_sync_run (created_at, id);

CREATE TABLE ifcam_sync_exception (
    id uuid PRIMARY KEY,
    sync_run_id uuid NOT NULL REFERENCES ifcam_sync_run (id) ON DELETE CASCADE,
    external_id text NOT NULL,
    code text NOT NULL,
    field text NOT NULL,
    detail text NOT NULL
);

CREATE INDEX ifcam_sync_exception_run_idx ON ifcam_sync_exception (sync_run_id);

CREATE TABLE ifcam_sync_change (
    id uuid PRIMARY KEY,
    sync_run_id uuid NOT NULL REFERENCES ifcam_sync_run (id) ON DELETE CASCADE,
    change_order integer NOT NULL,
    external_id text NOT NULL,
    action text NOT NULL,
    field text NOT NULL,
    before_value text NOT NULL,
    after_value text NOT NULL,
    cause text NOT NULL
);

CREATE INDEX ifcam_sync_change_run_idx ON ifcam_sync_change (sync_run_id, change_order);
