package com.avengers.cardgame.service;

import com.avengers.cardgame.model.BattleResult;
import com.avengers.cardgame.model.Hero;
import org.jetbrains.annotations.NotNull;

import java.util.List;

/**
 * Движок боя: рассчитывает три раунда «слот против слота».
 * <p>
 * Реализация использует внедряемый источник случайности, чтобы бой
 * можно было воспроизвести в тестах.
 */
public interface BattleEngine {

    /**
     * Проводит бой между двумя полными колодами.
     *
     * @param attackerDeck карточки атакующего в порядке слотов 1–3
     * @param defenderDeck карточки защищающегося в порядке слотов 1–3
     * @return результат из трёх раундов
     * @throws IllegalArgumentException если в любой колоде не ровно три карточки
     */
    @NotNull BattleResult fight(@NotNull List<Hero> attackerDeck, @NotNull List<Hero> defenderDeck);
}
