CREATE TABLE test_definitions (
    id BIGSERIAL PRIMARY KEY,
    code VARCHAR(64) NOT NULL UNIQUE,
    module_type VARCHAR(32) NOT NULL CHECK (module_type IN ('QUESTIONNAIRE', 'TMT')),
    version VARCHAR(32) NOT NULL,
    name_en VARCHAR(255) NOT NULL,
    name_hi VARCHAR(255) NOT NULL,
    description_en TEXT NOT NULL,
    description_hi TEXT NOT NULL,
    estimated_minutes INT NOT NULL,
    question_count INT NOT NULL DEFAULT 0,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE questions (
    id BIGSERIAL PRIMARY KEY,
    test_definition_id BIGINT NOT NULL REFERENCES test_definitions(id) ON DELETE CASCADE,
    external_item_id INT NOT NULL,
    dimension VARCHAR(16) NOT NULL,
    block_number INT NOT NULL CHECK (block_number BETWEEN 1 AND 4),
    active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    UNIQUE (test_definition_id, external_item_id)
);

CREATE TABLE question_options (
    id BIGSERIAL PRIMARY KEY,
    question_id BIGINT NOT NULL REFERENCES questions(id) ON DELETE CASCADE,
    option_key VARCHAR(4) NOT NULL CHECK (option_key IN ('A', 'B')),
    pole VARCHAR(8) NOT NULL,
    text_en TEXT NOT NULL,
    text_hi TEXT NOT NULL,
    UNIQUE (question_id, option_key)
);

CREATE TABLE test_attempts (
    id BIGSERIAL PRIMARY KEY,
    student_id BIGINT NOT NULL REFERENCES students(id) ON DELETE CASCADE,
    test_definition_id BIGINT NOT NULL REFERENCES test_definitions(id),
    status VARCHAR(32) NOT NULL CHECK (status IN ('IN_PROGRESS', 'SUBMITTED', 'EXPIRED')),
    language_used VARCHAR(8) NOT NULL DEFAULT 'EN',
    started_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    submitted_at TIMESTAMPTZ,
    duration_seconds INT,
    metadata JSONB
);

CREATE INDEX idx_test_attempts_student_test ON test_attempts(student_id, test_definition_id, started_at DESC);

CREATE TABLE answers (
    id BIGSERIAL PRIMARY KEY,
    attempt_id BIGINT NOT NULL REFERENCES test_attempts(id) ON DELETE CASCADE,
    question_id BIGINT NOT NULL REFERENCES questions(id),
    chosen_option_id BIGINT NOT NULL REFERENCES question_options(id),
    chosen_pole VARCHAR(8) NOT NULL,
    shown_order VARCHAR(4) NOT NULL CHECK (shown_order IN ('AB', 'BA')),
    block_number INT NOT NULL,
    display_index INT NOT NULL,
    response_time_ms BIGINT,
    answered_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    UNIQUE (attempt_id, question_id)
);

CREATE INDEX idx_answers_attempt_id ON answers(attempt_id);

CREATE TABLE question_flags (
    id BIGSERIAL PRIMARY KEY,
    attempt_id BIGINT NOT NULL REFERENCES test_attempts(id) ON DELETE CASCADE,
    question_id BIGINT NOT NULL REFERENCES questions(id),
    student_id BIGINT NOT NULL REFERENCES students(id) ON DELETE CASCADE,
    language_used VARCHAR(8) NOT NULL,
    note VARCHAR(500),
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    UNIQUE (attempt_id, question_id)
);

CREATE TABLE results (
    id BIGSERIAL PRIMARY KEY,
    attempt_id BIGINT NOT NULL UNIQUE REFERENCES test_attempts(id) ON DELETE CASCADE,
    student_id BIGINT NOT NULL REFERENCES students(id) ON DELETE CASCADE,
    test_definition_id BIGINT NOT NULL REFERENCES test_definitions(id),
    result_code VARCHAR(32) NOT NULL,
    scores JSONB NOT NULL,
    computed_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_results_student_id ON results(student_id);

