package com.avengers.cardgame.repository.impl;

/**
 * Изменение состояния одного участника боя.
 * <p>
 * Используется репозиторием, чтобы применить PvP- и PvE-итоги
 * через один и тот же путь обновления.
 *
 * @param userId            идентификатор игрока
 * @param gems              начисляемая валюта
 * @param ratingDelta       изменение рейтинга
 * @param winsIncrement     прирост побед в PvP
 * @param lossesIncrement   прирост поражений в PvP
 * @param attacksIncrement  прирост PvP-атак за сутки
 * @param botWinsIncrement  прирост награждённых побед над ботами за сутки
 */
record BattlePlayerChange(
        long userId,
        int gems,
        int ratingDelta,
        int winsIncrement,
        int lossesIncrement,
        int attacksIncrement,
        int botWinsIncrement
) {
}
