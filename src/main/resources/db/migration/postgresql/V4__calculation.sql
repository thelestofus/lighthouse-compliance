CREATE TABLE scenario (
    id uuid PRIMARY KEY,
    name text NOT NULL,
    kind text NOT NULL CHECK (kind IN ('BASELINE', 'SIMULATION')),
    parameters text NOT NULL,
    current_run_id uuid,
    created_by text NOT NULL,
    created_at timestamptz NOT NULL,
    updated_at timestamptz NOT NULL,
    version bigint NOT NULL
);

INSERT INTO scenario (id, name, kind, parameters, current_run_id, created_by, created_at, updated_at, version)
VALUES ('00000000-0000-0000-0000-000000000001', 'Baseline', 'BASELINE',
        '{"referenceDate":"2026-12-10","reportingStart":"2026-01-01","reportingEnd":"2026-12-10","shortCourseMaxHours":20,"trainingWarningDaysShort":15,"trainingWarningDaysLong":30,"certificationWarningDays":60,"roleRegexMode":"CONTAINS","currency":"EUR"}',
        NULL, 'system', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, 0);

CREATE TABLE person (
    id uuid PRIMARY KEY,
    email_key text NOT NULL,
    CONSTRAINT person_email_key_uk UNIQUE (email_key)
);

CREATE TABLE calculation_run (
    id uuid PRIMARY KEY,
    scenario_id uuid NOT NULL REFERENCES scenario (id) ON DELETE CASCADE,
    reference_date date NOT NULL,
    parameters text NOT NULL,
    status text NOT NULL CHECK (status IN ('RUNNING', 'COMPLETED', 'FAILED')),
    started_at timestamptz NOT NULL,
    finished_at timestamptz,
    correlation_id text NOT NULL,
    counts text
);

CREATE INDEX calculation_run_scenario_idx ON calculation_run (scenario_id, started_at);

CREATE TABLE person_result (
    id uuid PRIMARY KEY,
    run_id uuid NOT NULL REFERENCES calculation_run (id) ON DELETE CASCADE,
    person_id uuid NOT NULL REFERENCES person (id),
    active boolean NOT NULL,
    category text NOT NULL,
    primary_bu text,
    bu_supported boolean NOT NULL,
    pifor_group text,
    manager_person_id uuid REFERENCES person (id),
    state text NOT NULL,
    obligations integer NOT NULL,
    non_compliant integer NOT NULL,
    at_risk integer NOT NULL,
    compliant_count integer NOT NULL,
    CONSTRAINT person_result_uk UNIQUE (run_id, person_id)
);

CREATE INDEX person_result_manager_idx ON person_result (run_id, manager_person_id);

CREATE TABLE obligation_result (
    id uuid PRIMARY KEY,
    run_id uuid NOT NULL REFERENCES calculation_run (id) ON DELETE CASCADE,
    person_id uuid NOT NULL REFERENCES person (id),
    course_id text NOT NULL,
    kind text NOT NULL,
    deadline date NOT NULL,
    deadline_source text NOT NULL,
    window_days integer NOT NULL,
    duration_hours numeric(14, 6),
    training_status text NOT NULL,
    compliance_status text NOT NULL,
    evidence_date date,
    evidence_activity_id uuid,
    completed_late boolean NOT NULL,
    CONSTRAINT obligation_result_uk UNIQUE (run_id, person_id, course_id)
);

CREATE TABLE rate_result (
    id uuid PRIMARY KEY,
    run_id uuid NOT NULL REFERENCES calculation_run (id) ON DELETE CASCADE,
    rate text NOT NULL,
    scope_type text NOT NULL CHECK (scope_type IN ('COMPANY', 'BU', 'CATEGORY', 'COURSE')),
    scope_key text NOT NULL,
    numerator bigint NOT NULL,
    denominator bigint NOT NULL,
    CONSTRAINT rate_result_uk UNIQUE (run_id, rate, scope_type, scope_key)
);

CREATE TABLE kpi_result (
    id uuid PRIMARY KEY,
    run_id uuid NOT NULL REFERENCES calculation_run (id) ON DELETE CASCADE,
    kpi text NOT NULL,
    scope_type text NOT NULL CHECK (scope_type IN ('COMPANY', 'BU', 'CATEGORY', 'COURSE')),
    scope_key text NOT NULL,
    value numeric(24, 10),
    detail text NOT NULL,
    CONSTRAINT kpi_result_uk UNIQUE (run_id, kpi, scope_type, scope_key)
);

CREATE TABLE activity_identity (
    id uuid PRIMARY KEY,
    run_id uuid NOT NULL REFERENCES calculation_run (id) ON DELETE CASCADE,
    activity_id uuid NOT NULL,
    person_id uuid REFERENCES person (id),
    status text NOT NULL CHECK (status IN ('RESOLVED', 'UNRESOLVED', 'CONFLICT')),
    CONSTRAINT activity_identity_uk UNIQUE (run_id, activity_id)
);

CREATE INDEX activity_identity_status_idx ON activity_identity (run_id, status);

CREATE TABLE calculation_diagnostic (
    id uuid PRIMARY KEY,
    run_id uuid NOT NULL REFERENCES calculation_run (id) ON DELETE CASCADE,
    code text NOT NULL,
    subject_type text NOT NULL,
    subject_id text NOT NULL,
    detail text NOT NULL
);

CREATE INDEX calculation_diagnostic_run_idx ON calculation_diagnostic (run_id, code);
