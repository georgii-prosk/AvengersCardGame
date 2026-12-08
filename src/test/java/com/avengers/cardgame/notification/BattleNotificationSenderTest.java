package com.avengers.cardgame.notification;

import com.avengers.cardgame.bot.Bot;
import com.avengers.cardgame.messaging.Outgoing;
import com.avengers.cardgame.model.BattleOpponent;
import com.avengers.cardgame.model.BattleResult;
import com.avengers.cardgame.model.BattleRewards;
import com.avengers.cardgame.model.BattleRound;
import com.avengers.cardgame.model.BattleSide;
import com.avengers.cardgame.model.Hero;
import com.avengers.cardgame.model.HeroRarity;
import com.avengers.cardgame.presentation.BattleRenderer;
import com.avengers.cardgame.dto.BattleReport;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

/**
 * Тесты для {@link BattleNotificationSender}.
 */
class BattleNotificationSenderTest {

    @Test
    @DisplayName("Отправляет защищающемуся уведомление о бое")
    void sendsDefenseNotification() {
        List<Outgoing> sent = new ArrayList<>();
        Bot sender = (message, chatId) -> sent.add(new Outgoing(chatId, message));
        BattleNotificationSender notifier = new BattleNotificationSender(
                new BattleRenderer("💎"), () -> sender);

        notifier.notifyDefender(42L, report());

        Assertions.assertEquals(1, sent.size());
        Assertions.assertEquals(42L, sent.getFirst().chatId());
        String text = sent.getFirst().message().text();
        Assertions.assertTrue(text.contains("На тебя напали"));
        Assertions.assertTrue(text.contains("Победа"));
        Assertions.assertTrue(text.contains("+30"));
    }

    @Test
    @DisplayName("Не падает, если отправитель ещё не подключён")
    void ignoresNotificationWithoutSender() {
        BattleNotificationSender notifier = new BattleNotificationSender(
                new BattleRenderer("💎"), () -> null);

        Assertions.assertDoesNotThrow(() -> notifier.notifyDefender(42L, report()));
    }

    private BattleReport report() {
        Hero attacker = new Hero(1L, "Attacker", HeroRarity.COMMON, 10, 10, 10, "");
        Hero defender = new Hero(2L, "Defender", HeroRarity.COMMON, 20, 20, 20, "");
        BattleResult result = new BattleResult(List.of(
                new BattleRound(1, attacker, defender, BattleSide.DEFENDER),
                new BattleRound(2, attacker, defender, BattleSide.DEFENDER),
                new BattleRound(3, attacker, defender, BattleSide.DEFENDER)));
        return new BattleReport(
                true,
                new BattleOpponent(2L, "Defender", 1000),
                result,
                false,
                new BattleRewards(20, -15, false),
                new BattleRewards(30, 10, false),
                1,
                10);
    }
}
