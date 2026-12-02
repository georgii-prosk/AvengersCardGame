CREATE TABLE IF NOT EXISTS promo_codes (
    id               BIGSERIAL PRIMARY KEY,
    code             VARCHAR(32) NOT NULL UNIQUE
        CHECK (code = UPPER(code) AND code ~ '^[A-Z0-9_]{4,32}$'),
    activation_limit INTEGER     NOT NULL DEFAULT 0 CHECK (activation_limit >= 0),
    expires_on       DATE,
    active           BOOLEAN     NOT NULL DEFAULT TRUE,
    rewards          JSONB       NOT NULL CHECK (jsonb_typeof(rewards) = 'array'),
    created_at       TIMESTAMP   NOT NULL DEFAULT NOW()
);

CREATE TABLE IF NOT EXISTS promo_activations (
    id              BIGSERIAL PRIMARY KEY,
    promo_code_id   BIGINT    NOT NULL,
    user_id         BIGINT    NOT NULL,
    granted_rewards JSONB     NOT NULL CHECK (jsonb_typeof(granted_rewards) = 'array'),
    activated_at    TIMESTAMP NOT NULL DEFAULT NOW(),
    UNIQUE (promo_code_id, user_id),
    FOREIGN KEY (promo_code_id) REFERENCES promo_codes(id),
    FOREIGN KEY (user_id) REFERENCES users(telegram_id)
);

CREATE INDEX IF NOT EXISTS idx_promo_activations_user ON promo_activations(user_id);
