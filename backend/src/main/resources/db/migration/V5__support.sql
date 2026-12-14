CREATE SEQUENCE support_ticket_number_seq START 1;

CREATE TABLE support_ticket (
    id         bigserial PRIMARY KEY,
    number     integer      NOT NULL UNIQUE DEFAULT nextval('support_ticket_number_seq'),
    user_id    uuid         REFERENCES app_user (id) ON DELETE SET NULL,
    name       varchar(60)  NOT NULL,
    email      citext       NOT NULL,
    category   varchar(10)  NOT NULL CHECK (category IN ('PLANNING', 'ACCOUNT', 'BUG', 'OTHER')),
    subject    varchar(120) NOT NULL,
    message    text         NOT NULL,
    status     varchar(6)   NOT NULL DEFAULT 'OPEN' CHECK (status IN ('OPEN', 'CLOSED')),
    created_at timestamptz  NOT NULL DEFAULT now()
);

ALTER SEQUENCE support_ticket_number_seq OWNED BY support_ticket.number;
CREATE INDEX support_ticket_user_idx ON support_ticket (user_id);
