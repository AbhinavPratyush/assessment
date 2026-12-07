CREATE TABLE tmt_layouts (
    id BIGSERIAL PRIMARY KEY,
    part_type VARCHAR(32) NOT NULL CHECK (part_type IN ('PRACTICE_A', 'TEST_A', 'PRACTICE_B', 'TEST_B')),
    version VARCHAR(32) NOT NULL,
    canvas_width INT NOT NULL,
    canvas_height INT NOT NULL,
    nodes JSONB NOT NULL,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    UNIQUE (part_type, version)
);

CREATE TABLE tmt_trials (
    id BIGSERIAL PRIMARY KEY,
    attempt_id BIGINT NOT NULL REFERENCES test_attempts(id) ON DELETE CASCADE,
    part_type VARCHAR(32) NOT NULL CHECK (part_type IN ('PRACTICE_A', 'TEST_A', 'PRACTICE_B', 'TEST_B')),
    trial_number INT NOT NULL DEFAULT 1,
    status VARCHAR(32) NOT NULL CHECK (status IN ('COMPLETED', 'INCOMPLETE_TIMEOUT', 'REJECTED')),
    duration_ms BIGINT NOT NULL,
    error_count INT NOT NULL DEFAULT 0,
    device_type VARCHAR(64),
    pointer_type VARCHAR(64),
    screen_width INT,
    screen_height INT,
    browser VARCHAR(255),
    started_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    completed_at TIMESTAMPTZ
);

CREATE INDEX idx_tmt_trials_attempt_id ON tmt_trials(attempt_id);

CREATE TABLE tmt_taps (
    id BIGSERIAL PRIMARY KEY,
    trial_id BIGINT NOT NULL REFERENCES tmt_trials(id) ON DELETE CASCADE,
    tap_index INT NOT NULL,
    expected_label VARCHAR(16) NOT NULL,
    tapped_label VARCHAR(16) NOT NULL,
    correct BOOLEAN NOT NULL,
    t_ms DOUBLE PRECISION NOT NULL,
    interval_ms DOUBLE PRECISION NOT NULL,
    x DOUBLE PRECISION NOT NULL,
    y DOUBLE PRECISION NOT NULL
);

CREATE INDEX idx_tmt_taps_trial_id ON tmt_taps(trial_id);

-- Seeded EMPTY: norms must only be imported once n >= 30 per age year (13-17) from pilot.
CREATE TABLE tmt_norms (
    id BIGSERIAL PRIMARY KEY,
    age_years INT NOT NULL CHECK (age_years BETWEEN 13 AND 17),
    metric VARCHAR(32) NOT NULL CHECK (metric IN ('time_A', 'time_B', 'B_minus_A', 'B_over_A', 'errors_A', 'errors_B')),
    mean DOUBLE PRECISION NOT NULL,
    sd DOUBLE PRECISION NOT NULL CHECK (sd > 0),
    n INT NOT NULL CHECK (n >= 1),
    scale VARCHAR(8) NOT NULL DEFAULT 'raw' CHECK (scale IN ('raw', 'log')),
    source VARCHAR(255) NOT NULL,
    version VARCHAR(32) NOT NULL,
    imported_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    UNIQUE (age_years, metric, version)
);

CREATE TABLE reports (
    id BIGSERIAL PRIMARY KEY,
    attempt_id BIGINT NOT NULL UNIQUE REFERENCES test_attempts(id) ON DELETE CASCADE,
    student_id BIGINT NOT NULL REFERENCES students(id) ON DELETE CASCADE,
    language VARCHAR(8) NOT NULL CHECK (language IN ('EN', 'HI', 'BOTH')),
    pdf_path VARCHAR(512),
    download_token_hash VARCHAR(128),
    token_expires_at TIMESTAMPTZ,
    email_status VARCHAR(16) NOT NULL DEFAULT 'PENDING' CHECK (email_status IN ('PENDING', 'SENT', 'FAILED')),
    retries INT NOT NULL DEFAULT 0,
    last_error TEXT,
    sent_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_reports_student_id ON reports(student_id);

