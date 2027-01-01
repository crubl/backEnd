CREATE TABLE users (
    id BIGSERIAL PRIMARY KEY,
    username VARCHAR(100) NOT NULL UNIQUE,
    password VARCHAR(255) NOT NULL,
    role VARCHAR(30) NOT NULL
);

ALTER TABLE players
    ADD COLUMN user_id BIGINT;

ALTER TABLE players
    ADD CONSTRAINT fk_players_user FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE SET NULL;

CREATE UNIQUE INDEX uq_players_user_id ON players(user_id) WHERE user_id IS NOT NULL;
