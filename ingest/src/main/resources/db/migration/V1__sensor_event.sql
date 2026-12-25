CREATE EXTENSION IF NOT EXISTS timescaledb;

CREATE TABLE sensor_event (
                              event_id     uuid        NOT NULL,
                              equipment_id text        NOT NULL,
                              line_id      text        NOT NULL,
                              process      text        NOT NULL,
                              seq          bigint      NOT NULL,
                              event_time   timestamptz NOT NULL,
                              received_at  timestamptz NOT NULL DEFAULT now(),
                              temperature  double precision,
                              vibration    double precision,
                              current_amp  double precision,
                              status       text        NOT NULL,
                              PRIMARY KEY (event_id, event_time)
);

SELECT create_hypertable('sensor_event', by_range('event_time', INTERVAL '1 day'));

CREATE INDEX ON sensor_event (equipment_id, event_time DESC);