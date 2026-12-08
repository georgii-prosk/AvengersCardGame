package com.avengers.cardgame.service;

import com.avengers.cardgame.exception.BattleInProgressException;
import com.avengers.cardgame.service.impl.BattleGuard;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Тесты для {@link BattleGuard}.
 */
class BattleGuardTest {

    @Test
    @DisplayName("Не даёт начать второй бой того же игрока")
    void rejectsConcurrentBattle() throws Exception {
        BattleGuard guard = new BattleGuard();
        guard.begin(1L);

        Assertions.assertThrows(BattleInProgressException.class,
                () -> guard.begin(1L));
    }

    @Test
    @DisplayName("Позволяет начать бой после завершения предыдущего")
    void allowsBattleAfterEnd() throws Exception {
        BattleGuard guard = new BattleGuard();
        guard.begin(1L);
        guard.end(1L);

        Assertions.assertDoesNotThrow(() -> guard.begin(1L));
    }

    @Test
    @DisplayName("Не блокирует разных игроков")
    void allowsBattlesOfDifferentPlayers() throws Exception {
        BattleGuard guard = new BattleGuard();
        guard.begin(1L);

        Assertions.assertDoesNotThrow(() -> guard.begin(2L));
    }
}
