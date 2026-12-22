-- V1: identity, roles, departments, areas
-- Source: Blueprint 4.2/4.3 (v1.1), SRS v0.3 FD-14, FD-24, FD-27, FD-28, FD-34

CREATE TABLE roles (
    id          UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    code        VARCHAR(30)  NOT NULL UNIQUE,
    name        VARCHAR(80)  NOT NULL,
    description VARCHAR(300),
    created_at  TIMESTAMPTZ  NOT NULL DEFAULT now()
);

CREATE TABLE users (
    id                 UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    email              VARCHAR(254) NOT NULL,
    phone              VARCHAR(20),
    password_hash      VARCHAR(255) NOT NULL,
    account_status     VARCHAR(20)  NOT NULL DEFAULT 'ACTIVE',
    failed_login_count INTEGER      NOT NULL DEFAULT 0,
    locked_until       TIMESTAMPTZ,
    email_verified_at  TIMESTAMPTZ,
    created_at         TIMESTAMPTZ  NOT NULL DEFAULT now(),
    updated_at         TIMESTAMPTZ  NOT NULL DEFAULT now(),
    version            BIGINT       NOT NULL DEFAULT 0,
    CONSTRAINT ck_users_status CHECK (account_status IN ('ACTIVE', 'LOCKED', 'DISABLED')),
    CONSTRAINT ck_users_email_normalised CHECK (email = lower(btrim(email))),
    CONSTRAINT ck_users_failed_login CHECK (failed_login_count >= 0)
);
-- FD-14: email is the unique login identifier; phone is optional and not unique.
CREATE UNIQUE INDEX ux_users_email ON users (email);

CREATE TABLE citizen_profiles (
    user_id            UUID PRIMARY KEY REFERENCES users (id),
    display_name       VARCHAR(120) NOT NULL,
    preferred_language VARCHAR(20),
    address_text       VARCHAR(300),
    created_at         TIMESTAMPTZ  NOT NULL DEFAULT now(),
    updated_at         TIMESTAMPTZ  NOT NULL DEFAULT now()
);

CREATE TABLE departments (
    id            UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    code          VARCHAR(40)  NOT NULL UNIQUE,
    name          VARCHAR(150) NOT NULL,
    description   VARCHAR(500),
    contact_email VARCHAR(254),
    is_triage     BOOLEAN      NOT NULL DEFAULT FALSE,
    active        BOOLEAN      NOT NULL DEFAULT TRUE,
    created_at    TIMESTAMPTZ  NOT NULL DEFAULT now(),
    updated_at    TIMESTAMPTZ  NOT NULL DEFAULT now(),
    -- FD-27 / BR-25: the triage department can never be deactivated
    CONSTRAINT ck_departments_triage_active CHECK (NOT is_triage OR active)
);
-- FD-27: exactly one triage department
CREATE UNIQUE INDEX ux_departments_single_triage ON departments (is_triage) WHERE is_triage;

CREATE TABLE areas (
    id         UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    code       VARCHAR(40)  NOT NULL UNIQUE,
    name       VARCHAR(120) NOT NULL,
    active     BOOLEAN      NOT NULL DEFAULT TRUE,
    sort_order INTEGER      NOT NULL DEFAULT 0,
    created_at TIMESTAMPTZ  NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ  NOT NULL DEFAULT now()
);

CREATE TABLE user_role_assignments (
    id            UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id       UUID        NOT NULL REFERENCES users (id),
    role_id       UUID        NOT NULL REFERENCES roles (id),
    department_id UUID REFERENCES departments (id),
    created_at    TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT ux_user_role UNIQUE (user_id, role_id)
);
CREATE INDEX ix_user_role_assignments_role ON user_role_assignments (role_id);

CREATE TABLE department_memberships (
    id            UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id       UUID        NOT NULL REFERENCES users (id),
    department_id UUID        NOT NULL REFERENCES departments (id),
    active        BOOLEAN     NOT NULL DEFAULT TRUE,
    started_at    TIMESTAMPTZ NOT NULL DEFAULT now(),
    ended_at      TIMESTAMPTZ,
    created_at    TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT ck_membership_end CHECK (ended_at IS NULL OR ended_at >= started_at)
);
-- FD-28: one active department membership per staff user in the MVP
CREATE UNIQUE INDEX ux_membership_one_active_per_user ON department_memberships (user_id) WHERE active;
CREATE INDEX ix_membership_department ON department_memberships (department_id) WHERE active;
