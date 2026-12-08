package com.avengers.cardgame.notification;

import com.avengers.cardgame.dto.BattleReport;

/**
 * Уведомляет защищающегося о завершённом PvP-бое.
 */
public interface BattleNotifier {

    /**
     * Отправляет уведомление защищающемуся.
     *
     * @param defenderId идентификатор защищающегося
     * @param report     отчёт о бое
     */
    void notifyDefender(long defenderId, BattleReport report);
}
