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

-- Учётная запись администратора для управления сервисом (пароль: admin123)
INSERT INTO users (username, password, role)
VALUES ('admin', '$2a$10$jmDMvh6E8kXD1FjWeQkZNOsfLigS0cduHC3ri460HBcZ4TJAgHGtK', 'ADMIN')
ON CONFLICT (username) DO NOTHING;
