package com.avengers.cardgame.model;

import org.jetbrains.annotations.NotNull;

import java.util.Objects;

/**
 * Результат одного раунда боя.
 * <p>
 * В раунде встречаются карточки одного и того же слота атакующего
 * и защищающегося. Победитель определяется движком боя.
 *
 * @param slot     номер слота от 1 до 3
 * @param attacker карточка атакующего
 * @param defender карточка защищающегося
 * @param winner   сторона, победившая в раунде
 */
public record BattleRound(
        int slot,
        @NotNull Hero attacker,
        @NotNull Hero defender,
        @NotNull BattleSide winner
) {

    /**
     * Создаёт результат раунда с проверкой инвариантов.
     *
     * @throws IllegalArgumentException если номер слота вне диапазона 1–3
     * @throws NullPointerException     если карточка или победитель равны {@code null}
     */
    public BattleRound {
        if (slot < 1 || slot > Deck.SLOT_COUNT) {
            throw new IllegalArgumentException("Round slot must be between 1 and " + Deck.SLOT_COUNT);
        }
        Objects.requireNonNull(attacker, "Attacker card must not be null");
        Objects.requireNonNull(defender, "Defender card must not be null");
        Objects.requireNonNull(winner, "Round winner must not be null");
    }
}
