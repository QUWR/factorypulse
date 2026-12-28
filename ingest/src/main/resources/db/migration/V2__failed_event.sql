CREATE TABLE failed_event (
                              id          bigserial   PRIMARY KEY,
                              event_key   text,
                              payload     text        NOT NULL,
                              reason      text,
                              status      text        NOT NULL,
                              created_at  timestamptz NOT NULL DEFAULT now(),
                              replayed_at timestamptz
);