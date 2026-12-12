CREATE TABLE acceptance_run (
    id uuid PRIMARY KEY,
    executed_at timestamptz NOT NULL,
    environment text NOT NULL,
    recorded_by text NOT NULL,
    created_at timestamptz NOT NULL
);

CREATE INDEX acceptance_run_executed_idx ON acceptance_run (executed_at DESC, created_at DESC);

CREATE TABLE acceptance_case_result (
    run_id uuid NOT NULL REFERENCES acceptance_run (id) ON DELETE CASCADE,
    case_id text NOT NULL,
    role text NOT NULL,
    result text NOT NULL CHECK (result IN ('PASSED', 'FAILED', 'NOT_EXECUTED')),
    observed text NOT NULL,
    evidence text NOT NULL,
    PRIMARY KEY (run_id, case_id)
);

CREATE TABLE ai_quality_run (
    id uuid PRIMARY KEY,
    executed_at timestamptz NOT NULL,
    mode text NOT NULL,
    environment text NOT NULL,
    recorded_by text NOT NULL,
    created_at timestamptz NOT NULL
);

CREATE INDEX ai_quality_run_executed_idx ON ai_quality_run (executed_at DESC, created_at DESC);

CREATE TABLE ai_quality_item (
    run_id uuid NOT NULL REFERENCES ai_quality_run (id) ON DELETE CASCADE,
    position integer NOT NULL,
    role text NOT NULL,
    language text NOT NULL,
    question text NOT NULL,
    metric text NOT NULL,
    scope text NOT NULL,
    expected text NOT NULL,
    actual text NOT NULL,
    matched boolean,
    evidence text NOT NULL,
    PRIMARY KEY (run_id, position)
);
