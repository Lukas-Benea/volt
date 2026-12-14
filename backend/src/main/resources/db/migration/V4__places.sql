CREATE TABLE saved_place (
    id         uuid PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id    uuid         NOT NULL REFERENCES app_user (id) ON DELETE CASCADE,
    kind       varchar(6)   NOT NULL CHECK (kind IN ('HOME', 'WORK', 'CUSTOM')),
    label      varchar(60)  NOT NULL,
    address    varchar(200) NOT NULL,
    lat        double precision NOT NULL,
    lon        double precision NOT NULL,
    created_at timestamptz  NOT NULL DEFAULT now()
);

CREATE INDEX saved_place_user_idx ON saved_place (user_id);
CREATE UNIQUE INDEX saved_place_one_home ON saved_place (user_id) WHERE kind = 'HOME';
CREATE UNIQUE INDEX saved_place_one_work ON saved_place (user_id) WHERE kind = 'WORK';

CREATE TABLE recent_search (
    id          uuid PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id     uuid         NOT NULL REFERENCES app_user (id) ON DELETE CASCADE,
    label       varchar(200) NOT NULL,
    lat         double precision NOT NULL,
    lon         double precision NOT NULL,
    searched_at timestamptz  NOT NULL DEFAULT now(),
    UNIQUE (user_id, label)
);
