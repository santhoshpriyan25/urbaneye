-- UrbanEye PostgreSQL schema
-- The backend creates/updates these tables automatically (JPA ddl-auto=update).
-- Use this file to create the schema manually or for documentation / viva.
-- Run:  psql -U civicpulse -d civicpulse -f database/schema.sql

CREATE TABLE IF NOT EXISTS users (
    id              BIGSERIAL PRIMARY KEY,
    full_name       VARCHAR(100) NOT NULL,
    email           VARCHAR(150) NOT NULL UNIQUE,
    password_hash   VARCHAR(100) NOT NULL,
    phone           VARCHAR(20),
    role            VARCHAR(20)  NOT NULL CHECK (role IN ('CITIZEN','ADMIN')),
    created_at      TIMESTAMPTZ  NOT NULL DEFAULT now()
);

CREATE TABLE IF NOT EXISTS departments (
    id              BIGSERIAL PRIMARY KEY,
    name            VARCHAR(100) NOT NULL UNIQUE,
    description     VARCHAR(300),
    contact_email   VARCHAR(150)
);

CREATE TABLE IF NOT EXISTS issue_categories (
    id                     BIGSERIAL PRIMARY KEY,
    code                   VARCHAR(40)  NOT NULL UNIQUE,
    name                   VARCHAR(80)  NOT NULL UNIQUE,
    severity_weight        INT          NOT NULL CHECK (severity_weight BETWEEN 1 AND 5),
    description            VARCHAR(300),
    default_department_id  BIGINT REFERENCES departments(id) ON DELETE SET NULL
);

CREATE TABLE IF NOT EXISTS complaints (
    id                BIGSERIAL PRIMARY KEY,
    complaint_code    VARCHAR(40)   NOT NULL UNIQUE,
    title             VARCHAR(150)  NOT NULL,
    description       VARCHAR(2000) NOT NULL,
    category_id       BIGINT        NOT NULL REFERENCES issue_categories(id),
    reporter_id       BIGINT        NOT NULL REFERENCES users(id),
    department_id     BIGINT        REFERENCES departments(id) ON DELETE SET NULL,
    status            VARCHAR(20)   NOT NULL CHECK (status IN ('SUBMITTED','UNDER_REVIEW','ASSIGNED','IN_PROGRESS','RESOLVED','REOPENED')),
    priority          VARCHAR(20)   NOT NULL CHECK (priority IN ('LOW','MEDIUM','HIGH','CRITICAL')),
    priority_score    INT           NOT NULL DEFAULT 0,
    priority_reason   VARCHAR(300),
    impact_level      VARCHAR(20)   NOT NULL CHECK (impact_level IN ('INDIVIDUAL','STREET','NEIGHBOURHOOD','CITY_WIDE')),
    latitude          DOUBLE PRECISION NOT NULL CHECK (latitude BETWEEN -90 AND 90),
    longitude         DOUBLE PRECISION NOT NULL CHECK (longitude BETWEEN -180 AND 180),
    address           VARCHAR(255),
    citizen_verified  BOOLEAN,
    duplicate_of_id   BIGINT REFERENCES complaints(id) ON DELETE SET NULL,
    created_at        TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at        TIMESTAMPTZ NOT NULL DEFAULT now(),
    resolved_at       TIMESTAMPTZ
);
CREATE INDEX IF NOT EXISTS idx_complaints_status   ON complaints(status);
CREATE INDEX IF NOT EXISTS idx_complaints_category ON complaints(category_id);
CREATE INDEX IF NOT EXISTS idx_complaints_reporter ON complaints(reporter_id);
CREATE INDEX IF NOT EXISTS idx_complaints_created  ON complaints(created_at);

CREATE TABLE IF NOT EXISTS complaint_images (
    id            BIGSERIAL PRIMARY KEY,
    complaint_id  BIGINT       NOT NULL REFERENCES complaints(id) ON DELETE CASCADE,
    file_name     VARCHAR(255) NOT NULL,
    url           VARCHAR(500) NOT NULL,
    content_type  VARCHAR(50)  NOT NULL,
    size_bytes    BIGINT       NOT NULL CHECK (size_bytes > 0),
    image_type    VARCHAR(20)  NOT NULL CHECK (image_type IN ('ISSUE','RESOLUTION')),
    uploaded_at   TIMESTAMPTZ  NOT NULL DEFAULT now()
);

CREATE TABLE IF NOT EXISTS complaint_updates (
    id            BIGSERIAL PRIMARY KEY,
    complaint_id  BIGINT      NOT NULL REFERENCES complaints(id) ON DELETE CASCADE,
    from_status   VARCHAR(20),
    to_status     VARCHAR(20) NOT NULL,
    remark        VARCHAR(500),
    updated_by    BIGINT      NOT NULL REFERENCES users(id),
    created_at    TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE TABLE IF NOT EXISTS complaint_feedback (
    id            BIGSERIAL PRIMARY KEY,
    complaint_id  BIGINT      NOT NULL REFERENCES complaints(id) ON DELETE CASCADE,
    user_id       BIGINT      NOT NULL REFERENCES users(id),
    confirmed     BOOLEAN     NOT NULL,
    rating        INT CHECK (rating BETWEEN 1 AND 5),
    comment       VARCHAR(500),
    created_at    TIMESTAMPTZ NOT NULL DEFAULT now()
);
