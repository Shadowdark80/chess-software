CREATE TABLE IF NOT EXISTS games (
    id          VARCHAR(64)              PRIMARY KEY,
    white_id    VARCHAR(64)              NOT NULL,
    white_name  VARCHAR(100)             NOT NULL,
    black_id    VARCHAR(64)              NOT NULL,
    black_name  VARCHAR(100)             NOT NULL,
    status      VARCHAR(20)              NOT NULL,
    outcome     VARCHAR(20),
    end_reason  VARCHAR(20),
    created_at  TIMESTAMP WITH TIME ZONE NOT NULL,
    updated_at  TIMESTAMP WITH TIME ZONE NOT NULL
);

CREATE TABLE IF NOT EXISTS moves (
    game_id     VARCHAR(64) NOT NULL REFERENCES games (id) ON DELETE CASCADE,
    ply         INT         NOT NULL,
    from_square CHAR(2)     NOT NULL,
    to_square   CHAR(2)     NOT NULL,
    PRIMARY KEY (game_id, ply)
);
