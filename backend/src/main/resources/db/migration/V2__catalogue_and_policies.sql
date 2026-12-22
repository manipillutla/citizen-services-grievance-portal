-- V2: SLA calendars, priority and SLA policies, catalogue, routing rules
-- Source: SRS FR-04A/04C/04D/04E/04G (v0.3), FD-12, FD-13, FD-21, FD-22, FD-23, FD-31

CREATE TABLE sla_calendars (
    id           UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    code         VARCHAR(40)  NOT NULL UNIQUE,
    name         VARCHAR(120) NOT NULL,
    time_zone    VARCHAR(50)  NOT NULL DEFAULT 'Asia/Kolkata',
    working_days SMALLINT[]   NOT NULL,          -- ISO day numbers, 1 = Monday ... 7 = Sunday
    day_start    TIME         NOT NULL,
    day_end      TIME         NOT NULL,
    active       BOOLEAN      NOT NULL DEFAULT TRUE,
    created_at   TIMESTAMPTZ  NOT NULL DEFAULT now(),
    updated_at   TIMESTAMPTZ  NOT NULL DEFAULT now(),
    CONSTRAINT ck_calendar_hours CHECK (day_end > day_start),
    CONSTRAINT ck_calendar_days CHECK (working_days <@ ARRAY[1,2,3,4,5,6,7]::SMALLINT[] AND cardinality(working_days) > 0)
);

CREATE TABLE sla_calendar_holidays (
    id           UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    calendar_id  UUID         NOT NULL REFERENCES sla_calendars (id) ON DELETE CASCADE,
    holiday_date DATE         NOT NULL,
    description  VARCHAR(150),
    CONSTRAINT ux_calendar_holiday UNIQUE (calendar_id, holiday_date)
);

CREATE TABLE priority_policies (
    id                       UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    code                     VARCHAR(40)  NOT NULL UNIQUE,
    name                     VARCHAR(120) NOT NULL,
    default_priority         VARCHAR(10)  NOT NULL,
    safety_risk_uplift       SMALLINT     NOT NULL DEFAULT 2,
    multiple_locations_uplift SMALLINT    NOT NULL DEFAULT 1,
    facility_outage_uplift   SMALLINT     NOT NULL DEFAULT 1,
    max_priority             VARCHAR(10)  NOT NULL DEFAULT 'URGENT',
    policy_version           INTEGER      NOT NULL DEFAULT 1,
    active                   BOOLEAN      NOT NULL DEFAULT TRUE,
    created_at               TIMESTAMPTZ  NOT NULL DEFAULT now(),
    updated_at               TIMESTAMPTZ  NOT NULL DEFAULT now(),
    CONSTRAINT ck_priority_default CHECK (default_priority IN ('LOW', 'NORMAL', 'HIGH', 'URGENT')),
    CONSTRAINT ck_priority_max CHECK (max_priority IN ('LOW', 'NORMAL', 'HIGH', 'URGENT')),
    CONSTRAINT ck_priority_uplifts CHECK (safety_risk_uplift BETWEEN 0 AND 3
        AND multiple_locations_uplift BETWEEN 0 AND 3 AND facility_outage_uplift BETWEEN 0 AND 3)
);

CREATE TABLE sla_policies (
    id                     UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    code                   VARCHAR(40)  NOT NULL UNIQUE,
    name                   VARCHAR(120) NOT NULL,
    priority               VARCHAR(10)  NOT NULL,
    calendar_id            UUID         NOT NULL REFERENCES sla_calendars (id),
    first_response_minutes INTEGER      NOT NULL,   -- business minutes
    resolution_minutes     INTEGER      NOT NULL,   -- business minutes
    pause_on_waiting       BOOLEAN      NOT NULL DEFAULT TRUE,  -- FD-22
    warning_percent        SMALLINT     NOT NULL DEFAULT 80,    -- FD-23
    level2_percent         SMALLINT     NOT NULL DEFAULT 150,   -- FD-23
    policy_version         INTEGER      NOT NULL DEFAULT 1,
    effective_from         DATE         NOT NULL DEFAULT CURRENT_DATE,
    active                 BOOLEAN      NOT NULL DEFAULT TRUE,
    created_at             TIMESTAMPTZ  NOT NULL DEFAULT now(),
    updated_at             TIMESTAMPTZ  NOT NULL DEFAULT now(),
    CONSTRAINT ck_sla_priority CHECK (priority IN ('LOW', 'NORMAL', 'HIGH', 'URGENT')),
    CONSTRAINT ck_sla_minutes CHECK (first_response_minutes > 0 AND resolution_minutes > 0),
    CONSTRAINT ck_sla_percent CHECK (warning_percent BETWEEN 1 AND 99 AND level2_percent > 100)
);
-- one active default policy per priority and calendar
CREATE UNIQUE INDEX ux_sla_active_per_priority ON sla_policies (priority, calendar_id) WHERE active;

CREATE TABLE categories (
    id          UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    code        VARCHAR(40)  NOT NULL UNIQUE,
    name        VARCHAR(150) NOT NULL,
    description VARCHAR(500),
    sort_order  INTEGER      NOT NULL DEFAULT 0,
    active      BOOLEAN      NOT NULL DEFAULT TRUE,
    created_at  TIMESTAMPTZ  NOT NULL DEFAULT now(),
    updated_at  TIMESTAMPTZ  NOT NULL DEFAULT now()
);

CREATE TABLE subcategories (
    id                         UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    category_id                UUID         NOT NULL REFERENCES categories (id),
    code                       VARCHAR(60)  NOT NULL UNIQUE,
    name                       VARCHAR(150) NOT NULL,
    description                VARCHAR(500),
    form_guidance              VARCHAR(1000),
    sort_order                 INTEGER      NOT NULL DEFAULT 0,
    priority_policy_id         UUID         NOT NULL REFERENCES priority_policies (id),
    sla_policy_id              UUID REFERENCES sla_policies (id),  -- optional override; default SLA is by priority
    emergency_guidance_required BOOLEAN     NOT NULL DEFAULT FALSE,
    ask_safety_risk            BOOLEAN      NOT NULL DEFAULT FALSE,
    ask_multiple_locations     BOOLEAN      NOT NULL DEFAULT FALSE,
    ask_facility_outage        BOOLEAN      NOT NULL DEFAULT FALSE,
    active                     BOOLEAN      NOT NULL DEFAULT TRUE,
    created_at                 TIMESTAMPTZ  NOT NULL DEFAULT now(),
    updated_at                 TIMESTAMPTZ  NOT NULL DEFAULT now()
);
CREATE INDEX ix_subcategories_category ON subcategories (category_id);

-- routing_rules is the single source of routing (no default department column on subcategories).
CREATE TABLE routing_rules (
    id             UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    category_id    UUID        NOT NULL REFERENCES categories (id),
    subcategory_id UUID REFERENCES subcategories (id),   -- NULL = category-level rule
    area_id        UUID REFERENCES areas (id),           -- NULL = all areas (ward routing is P2)
    department_id  UUID        NOT NULL REFERENCES departments (id),
    rule_order     INTEGER     NOT NULL DEFAULT 100,     -- lower = evaluated first
    rule_version   INTEGER     NOT NULL DEFAULT 1,
    valid_from     DATE        NOT NULL DEFAULT CURRENT_DATE,
    valid_to       DATE,
    active         BOOLEAN     NOT NULL DEFAULT TRUE,
    created_at     TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at     TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT ck_routing_validity CHECK (valid_to IS NULL OR valid_to >= valid_from)
);
CREATE INDEX ix_routing_lookup ON routing_rules (category_id, subcategory_id, area_id) WHERE active;
