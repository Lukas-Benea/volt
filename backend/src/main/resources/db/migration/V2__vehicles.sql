CREATE TABLE vehicle_model (
    id                    bigserial PRIMARY KEY,
    make                  varchar(40)  NOT NULL,
    model                 varchar(60)  NOT NULL,
    variant               varchar(60)  NOT NULL,
    year_from             smallint     NOT NULL,
    usable_battery_kwh    numeric(5,1) NOT NULL,
    consumption_kwh_100km numeric(4,1) NOT NULL,
    max_dc_kw             numeric(5,1) NOT NULL,
    max_ac_kw             numeric(4,1) NOT NULL,
    connectors            varchar(10)[] NOT NULL,
    mass_kg               integer      NOT NULL,
    UNIQUE (make, model, variant)
);

CREATE TABLE vehicle (
    id                    uuid PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id               uuid         NOT NULL REFERENCES app_user (id) ON DELETE CASCADE,
    model_id              bigint       REFERENCES vehicle_model (id) ON DELETE SET NULL,
    nickname              varchar(40),
    make                  varchar(40)  NOT NULL,
    model                 varchar(60)  NOT NULL,
    usable_battery_kwh    numeric(5,1) NOT NULL CHECK (usable_battery_kwh > 0),
    consumption_kwh_100km numeric(4,1) NOT NULL CHECK (consumption_kwh_100km > 0),
    max_dc_kw             numeric(5,1) NOT NULL CHECK (max_dc_kw >= 0),
    max_ac_kw             numeric(4,1) NOT NULL CHECK (max_ac_kw > 0),
    connectors            varchar(10)[] NOT NULL,
    mass_kg               integer      NOT NULL CHECK (mass_kg > 0),
    last_soc_pct          smallint     NOT NULL DEFAULT 80 CHECK (last_soc_pct BETWEEN 0 AND 100),
    active                boolean      NOT NULL DEFAULT false,
    created_at            timestamptz  NOT NULL DEFAULT now()
);

CREATE INDEX vehicle_user_idx ON vehicle (user_id);
-- Exactly one active vehicle per user is enforced by the service; at most one by the database.
CREATE UNIQUE INDEX vehicle_one_active_per_user ON vehicle (user_id) WHERE active;
