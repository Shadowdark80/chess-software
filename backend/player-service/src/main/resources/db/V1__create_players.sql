CREATE TABLE IF NOT EXISTS players (
    id             UUID                     PRIMARY KEY,
    username       VARCHAR(20)              NOT NULL,
    username_lower VARCHAR(20)              NOT NULL UNIQUE,
    created_at     TIMESTAMP WITH TIME ZONE NOT NULL
);
