CREATE TABLE trip (
    id                uuid PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id           uuid          NOT NULL REFERENCES app_user (id) ON DELETE CASCADE,
    vehicle_id        uuid          REFERENCES vehicle (id) ON DELETE SET NULL,
    vehicle_label     varchar(110)  NOT NULL,
    title             varchar(120)  NOT NULL,
    origin_label      varchar(200)  NOT NULL,
    origin_lat        double precision NOT NULL,
    origin_lon        double precision NOT NULL,
    destination_label varchar(200)  NOT NULL,
    destination_lat   double precision NOT NULL,
    destination_lon   double precision NOT NULL,
    strategy          varchar(20)   NOT NULL CHECK (strategy IN ('FEWEST_STOPS', 'EARLIEST_ARRIVAL')),
    start_soc_pct     smallint      NOT NULL,
    reserve_pct       smallint      NOT NULL,
    arrival_soc_pct   smallint      NOT NULL,
    distance_m        integer       NOT NULL,
    drive_s           integer       NOT NULL,
    charge_s          integer       NOT NULL,
    energy_kwh        numeric(7,2)  NOT NULL,
    cost_estimate     numeric(8,2)  NOT NULL,
    currency          char(3)       NOT NULL,
    co2_saved_g       integer       NOT NULL,
    temperature_c     numeric(4,1),
    geometry          text          NOT NULL,
    elevation_profile jsonb         NOT NULL DEFAULT '[]',
    share_token       varchar(32)   UNIQUE,
    departure_at      timestamptz   NOT NULL,
    created_at        timestamptz   NOT NULL DEFAULT now()
);

CREATE INDEX trip_user_created_idx ON trip (user_id, created_at DESC);

CREATE TABLE trip_waypoint (
    id       bigserial PRIMARY KEY,
    trip_id  uuid         NOT NULL REFERENCES trip (id) ON DELETE CASCADE,
    position smallint     NOT NULL,
    label    varchar(200) NOT NULL,
    lat      double precision NOT NULL,
    lon      double precision NOT NULL,
    UNIQUE (trip_id, position)
);

CREATE TABLE trip_charging_stop (
    id             bigserial PRIMARY KEY,
    trip_id        uuid         NOT NULL REFERENCES trip (id) ON DELETE CASCADE,
    position       smallint     NOT NULL,
    ocm_id         bigint,
    name           varchar(200) NOT NULL,
    operator       varchar(120),
    lat            double precision NOT NULL,
    lon            double precision NOT NULL,
    power_kw       numeric(5,1) NOT NULL,
    connector      varchar(10)  NOT NULL,
    route_km       numeric(7,1) NOT NULL,
    arrive_soc_pct smallint     NOT NULL,
    depart_soc_pct smallint     NOT NULL,
    charge_s       integer      NOT NULL,
    cost_estimate  numeric(7,2) NOT NULL,
    UNIQUE (trip_id, position)
);
