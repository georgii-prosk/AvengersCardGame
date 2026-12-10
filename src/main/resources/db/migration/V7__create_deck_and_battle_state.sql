CREATE TABLE IF NOT EXISTS deck_slots (
    user_id BIGINT   NOT NULL,
    slot    SMALLINT NOT NULL CHECK (slot BETWEEN 1 AND 3),
    hero_id BIGINT   NOT NULL,
    PRIMARY KEY (user_id, slot),
    FOREIGN KEY (user_id) REFERENCES users(telegram_id)
);

CREATE TABLE IF NOT EXISTS player_battle_state (
    user_id        BIGINT PRIMARY KEY,
    rating         INTEGER  NOT NULL DEFAULT 1000 CHECK (rating >= 0),
    wins           INTEGER  NOT NULL DEFAULT 0 CHECK (wins >= 0),
    losses         INTEGER  NOT NULL DEFAULT 0 CHECK (losses >= 0),
    battle_day     DATE     NOT NULL DEFAULT CURRENT_DATE,
    attacks_today  INTEGER  NOT NULL DEFAULT 0 CHECK (attacks_today >= 0),
    bot_wins_today INTEGER  NOT NULL DEFAULT 0 CHECK (bot_wins_today >= 0),
    FOREIGN KEY (user_id) REFERENCES users(telegram_id)
);
