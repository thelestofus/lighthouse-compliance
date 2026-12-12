CREATE TABLE course_projection (
    course_id text PRIMARY KEY,
    title text NOT NULL,
    provider text NOT NULL,
    provider_content_id text NOT NULL,
    category text,
    duration_hours numeric(14, 6),
    active boolean NOT NULL,
    event_id uuid NOT NULL,
    updated_at timestamptz NOT NULL
);
