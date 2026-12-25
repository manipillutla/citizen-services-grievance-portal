-- Staff may edit their own name; citizen-specific address data stays in citizen_profiles.
CREATE TABLE staff_profiles (
    user_id UUID PRIMARY KEY REFERENCES users(id),
    display_name VARCHAR(120) NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now()
);
