CREATE TABLE IF NOT EXISTS finished_games (
    id          VARCHAR(64)              PRIMARY KEY,
    white_id    VARCHAR(64)              NOT NULL,
    white_name  VARCHAR(100)             NOT NULL,
    black_id    VARCHAR(64)              NOT NULL,
    black_name  VARCHAR(100)             NOT NULL,
    outcome     VARCHAR(10)              NOT NULL,
    reason      VARCHAR(20)              NOT NULL,
    started_at  TIMESTAMP WITH TIME ZONE NOT NULL,
    finished_at TIMESTAMP WITH TIME ZONE NOT NULL,
    archived_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS finished_game_moves (
    game_id     VARCHAR(64) NOT NULL REFERENCES finished_games (id),
    move_number INTEGER     NOT NULL,
    from_square CHAR(2)     NOT NULL,
    to_square   CHAR(2)     NOT NULL,
    PRIMARY KEY (game_id, move_number)
);

CREATE INDEX IF NOT EXISTS finished_games_finished ON finished_games (finished_at);
CREATE INDEX IF NOT EXISTS finished_games_white ON finished_games (white_id, finished_at);
CREATE INDEX IF NOT EXISTS finished_games_black ON finished_games (black_id, finished_at);
