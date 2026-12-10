package com.avengers.cardgame.exception;

import org.jetbrains.annotations.NotNull;

import java.time.Duration;
import java.util.Objects;

/**
 * Доменная ошибка: бой недоступен из-за кулдауна между боями.
 */
public class BattleCooldownException extends AppException {

    private final Duration remaining;

    /**
     * @param userId    идентификатор игрока
     * @param remaining оставшееся время кулдауна
     */
    public BattleCooldownException(long userId, @NotNull Duration remaining) {
        super("Battle cooldown is active: userId=" + userId
                + ", remainingSeconds=" + Objects.requireNonNull(remaining).toSeconds());
        this.remaining = remaining;
    }

    /**
     * @return оставшееся время кулдауна
     */
    public @NotNull Duration remaining() {
        return remaining;
    }
}
