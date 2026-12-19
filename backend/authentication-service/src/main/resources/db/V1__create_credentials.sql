CREATE TABLE IF NOT EXISTS credentials (
    player_id      UUID                     PRIMARY KEY,
    username       VARCHAR(20)              NOT NULL,
    username_lower VARCHAR(20)              NOT NULL UNIQUE,
    password_hash  VARCHAR(200)             NOT NULL,
    created_at     TIMESTAMP WITH TIME ZONE NOT NULL
);
