CREATE TABLE schools (
    id BIGSERIAL PRIMARY KEY,
    name VARCHAR(255) NOT NULL,
    code VARCHAR(64) NOT NULL UNIQUE,
    city VARCHAR(120),
    board VARCHAR(32) DEFAULT 'CBSE',
    is_custom BOOLEAN NOT NULL DEFAULT FALSE,
    max_tests_per_day INT NOT NULL DEFAULT 1,
    tmt_retake_days INT NOT NULL DEFAULT 30,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE class_groups (
    id BIGSERIAL PRIMARY KEY,
    code VARCHAR(32) NOT NULL UNIQUE,
    min_class INT NOT NULL,
    max_class INT NOT NULL,
    description VARCHAR(255) NOT NULL
);

CREATE TABLE students (
    id BIGSERIAL PRIMARY KEY,
    full_name VARCHAR(200) NOT NULL,
    class_level INT NOT NULL CHECK (class_level BETWEEN 8 AND 12),
    stream VARCHAR(64),
    section VARCHAR(32) NOT NULL,
    school_id BIGINT NOT NULL REFERENCES schools(id),
    roll_no VARCHAR(64) NOT NULL,
    dob DATE,
    gender VARCHAR(32),
    student_email VARCHAR(255) NOT NULL,
    email_verified BOOLEAN NOT NULL DEFAULT FALSE,
    parent_name VARCHAR(200) NOT NULL,
    parent_phone VARCHAR(32) NOT NULL,
    parent_email VARCHAR(255) NOT NULL,
    board VARCHAR(32) NOT NULL,
    preferred_language VARCHAR(8) NOT NULL CHECK (preferred_language IN ('EN', 'HI', 'BOTH')),
    class_group_id BIGINT NOT NULL REFERENCES class_groups(id),
    deleted_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE UNIQUE INDEX ux_students_school_class_roll_active
    ON students (school_id, class_level, UPPER(TRIM(roll_no)))
    WHERE deleted_at IS NULL;

CREATE UNIQUE INDEX ux_students_email_active
    ON students (LOWER(TRIM(student_email)))
    WHERE deleted_at IS NULL;

CREATE TABLE consents (
    id BIGSERIAL PRIMARY KEY,
    student_id BIGINT NOT NULL REFERENCES students(id) ON DELETE CASCADE,
    parent_name VARCHAR(200) NOT NULL,
    text_version VARCHAR(64) NOT NULL,
    language VARCHAR(8) NOT NULL,
    accepted_at TIMESTAMPTZ NOT NULL,
    ip VARCHAR(64),
    user_agent VARCHAR(512)
);

CREATE INDEX idx_consents_student_id ON consents(student_id);

CREATE TABLE email_otps (
    id BIGSERIAL PRIMARY KEY,
    student_id BIGINT NOT NULL REFERENCES students(id) ON DELETE CASCADE,
    email VARCHAR(255) NOT NULL,
    otp_hash VARCHAR(255) NOT NULL,
    expires_at TIMESTAMPTZ NOT NULL,
    attempts INT NOT NULL DEFAULT 0,
    consumed_at TIMESTAMPTZ,
    request_ip VARCHAR(64),
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_email_otps_email_created ON email_otps(LOWER(email), created_at DESC);

CREATE TABLE admin_users (
    id BIGSERIAL PRIMARY KEY,
    email VARCHAR(255) NOT NULL UNIQUE,
    password_hash VARCHAR(255) NOT NULL,
    full_name VARCHAR(200) NOT NULL,
    role VARCHAR(64) NOT NULL CHECK (role IN ('ROLE_ADMIN', 'ROLE_SCHOOL_COUNSELLOR')),
    school_id BIGINT REFERENCES schools(id),
    active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE refresh_tokens (
    id BIGSERIAL PRIMARY KEY,
    student_id BIGINT REFERENCES students(id) ON DELETE CASCADE,
    admin_user_id BIGINT REFERENCES admin_users(id) ON DELETE CASCADE,
    token_hash VARCHAR(128) NOT NULL UNIQUE,
    expires_at TIMESTAMPTZ NOT NULL,
    revoked_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CHECK ((student_id IS NOT NULL AND admin_user_id IS NULL) OR (student_id IS NULL AND admin_user_id IS NOT NULL))
);

CREATE INDEX idx_refresh_tokens_student ON refresh_tokens(student_id);

CREATE TABLE audit_log (
    id BIGSERIAL PRIMARY KEY,
    actor_type VARCHAR(32) NOT NULL,
    actor_id BIGINT,
    action VARCHAR(100) NOT NULL,
    target_type VARCHAR(64),
    target_id BIGINT,
    metadata JSONB,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_audit_log_created_at ON audit_log(created_at DESC);

