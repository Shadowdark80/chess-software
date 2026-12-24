CREATE TABLE IF NOT EXISTS rooms (
    code       CHAR(5)                  PRIMARY KEY,
    host_id    VARCHAR(64)              NOT NULL,
    host_name  VARCHAR(100)             NOT NULL,
    guest_id   VARCHAR(64),
    guest_name VARCHAR(100),
    status     VARCHAR(10)              NOT NULL,
    game_id    VARCHAR(64),
    created_at TIMESTAMP WITH TIME ZONE NOT NULL
);

CREATE INDEX IF NOT EXISTS rooms_status_created ON rooms (status, created_at);
