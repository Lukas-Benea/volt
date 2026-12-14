CREATE EXTENSION IF NOT EXISTS citext;

CREATE TABLE app_user (
    id            uuid PRIMARY KEY DEFAULT gen_random_uuid(),
    email         citext       NOT NULL UNIQUE,
    display_name  varchar(60)  NOT NULL,
    password_hash varchar(100) NOT NULL,
    created_at    timestamptz  NOT NULL DEFAULT now(),
    updated_at    timestamptz  NOT NULL DEFAULT now()
);

CREATE TABLE user_settings (
    user_id                   uuid PRIMARY KEY REFERENCES app_user (id) ON DELETE CASCADE,
    unit_system               varchar(2)   NOT NULL DEFAULT 'KM' CHECK (unit_system IN ('KM', 'MI')),
    avoid_highways            boolean      NOT NULL DEFAULT false,
    theme                     varchar(6)   NOT NULL DEFAULT 'SYSTEM' CHECK (theme IN ('SYSTEM', 'LIGHT', 'DARK')),
    default_reserve_pct       smallint     NOT NULL DEFAULT 15 CHECK (default_reserve_pct BETWEEN 5 AND 50),
    default_charge_target_pct smallint     NOT NULL DEFAULT 80 CHECK (default_charge_target_pct BETWEEN 50 AND 100),
    price_home_kwh            numeric(6,3) NOT NULL DEFAULT 0.30,
    price_ac_kwh              numeric(6,3) NOT NULL DEFAULT 0.49,
    price_dc_kwh              numeric(6,3) NOT NULL DEFAULT 0.69,
    currency                  char(3)      NOT NULL DEFAULT 'EUR',
    locale                    varchar(5)   NOT NULL DEFAULT 'en'
);
