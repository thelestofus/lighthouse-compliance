CREATE TABLE outbox_event (
    id uuid PRIMARY KEY,
    event_type text NOT NULL,
    payload text NOT NULL,
    correlation_id text NOT NULL,
    created_at timestamptz NOT NULL,
    attempts integer NOT NULL,
    next_attempt_at timestamptz NOT NULL,
    sent_at timestamptz,
    last_error_class text
);

CREATE INDEX outbox_event_pending_idx ON outbox_event (sent_at, next_attempt_at, created_at);

CREATE TABLE processed_event (
    event_id uuid PRIMARY KEY,
    event_type text NOT NULL,
    processed_at timestamptz NOT NULL
);

CREATE TABLE certification_projection (
    certification_id text PRIMARY KEY,
    person_id text NOT NULL,
    email_key text NOT NULL,
    name text NOT NULL,
    issuer text,
    obtained_date date,
    expiration_date date,
    role_relevant boolean NOT NULL,
    validation_state text NOT NULL,
    renews_certification_id text,
    event_id uuid NOT NULL,
    updated_at timestamptz NOT NULL
);

CREATE INDEX certification_projection_email_idx ON certification_projection (email_key);

CREATE TABLE assignment_projection (
    assignment_id text PRIMARY KEY,
    person_id text NOT NULL,
    email_key text NOT NULL,
    course_id text NOT NULL,
    type text NOT NULL,
    assigned_date date,
    target_date date,
    state text NOT NULL,
    event_id uuid NOT NULL,
    updated_at timestamptz NOT NULL
);

CREATE INDEX assignment_projection_email_idx ON assignment_projection (email_key);

CREATE TABLE request_projection (
    request_id text PRIMARY KEY,
    person_id text NOT NULL,
    course_id text,
    request_date date NOT NULL,
    cost_eur numeric(14, 2),
    paid boolean NOT NULL,
    state text NOT NULL,
    stage text,
    event_id uuid NOT NULL,
    updated_at timestamptz NOT NULL
);

CREATE TABLE recalculation_request (
    id uuid PRIMARY KEY,
    reason text NOT NULL,
    event_id uuid NOT NULL,
    correlation_id text NOT NULL,
    requested_at timestamptz NOT NULL
);

CREATE TABLE published_completion (
    activity_id uuid PRIMARY KEY,
    published_at timestamptz NOT NULL
);
