CREATE TABLE IF NOT EXISTS battle_history (
    id                    BIGSERIAL PRIMARY KEY,
    attacker_id           BIGINT      NOT NULL REFERENCES users(telegram_id),
    defender_id           BIGINT      REFERENCES users(telegram_id),
    bot                   BOOLEAN     NOT NULL,
    opponent_name         VARCHAR(128) NOT NULL,
    battle_day            DATE        NOT NULL,
    occurred_at           TIMESTAMPTZ NOT NULL,
    player_won            BOOLEAN     NOT NULL,
    rewarded              BOOLEAN     NOT NULL,
    attacker_gems         INTEGER     NOT NULL CHECK (attacker_gems >= 0),
    attacker_rating_delta INTEGER     NOT NULL,
    defender_gems         INTEGER     NOT NULL CHECK (defender_gems >= 0),
    defender_rating_delta INTEGER     NOT NULL,
    attacker_deck         JSONB       NOT NULL,
    defender_deck         JSONB       NOT NULL
);

CREATE INDEX IF NOT EXISTS idx_battle_history_attacker_time
    ON battle_history (attacker_id, occurred_at);

CREATE INDEX IF NOT EXISTS idx_battle_history_pair_time
    ON battle_history (attacker_id, defender_id, occurred_at);
