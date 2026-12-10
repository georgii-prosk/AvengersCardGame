package com.avengers.cardgame.presentation;

import com.avengers.cardgame.model.BattleResult;
import com.avengers.cardgame.model.BattleRound;
import com.avengers.cardgame.model.BattleSide;
import com.avengers.cardgame.model.BattleRewards;
import com.avengers.cardgame.model.Hero;
import com.avengers.cardgame.model.TopPlayer;
import com.avengers.cardgame.dto.BattleReport;
import com.avengers.cardgame.messaging.Message;
import org.jetbrains.annotations.NotNull;

import java.util.List;
import java.util.Objects;

/**
 * Формирует текстовые отчёты о боях и рейтинге.
 */
public class BattleRenderer {

    private final HeroRenderer heroRenderer = new HeroRenderer();
    private final String currencyEmoji;

    /**
     * @param currencyEmoji эмодзи игровой валюты
     */
    public BattleRenderer(@NotNull String currencyEmoji) {
        this.currencyEmoji = Objects.requireNonNull(currencyEmoji,
                "Currency emoji must not be null");
    }

    /**
     * Формирует отчёт о бое для игрока.
     *
     * @param report отчёт о бое
     * @return сообщение с результатом
     */
    public Message renderReport(@NotNull BattleReport report) {
        Objects.requireNonNull(report, "Battle report must not be null");

        StringBuilder text = new StringBuilder(report.pvp()
                ? "⚔️ PvP-бой"
                : "🤖 Бой с ботом");
        text.append(": ").append(report.opponent().name()).append("\n\n");
        text.append(report.playerWon() ? "🏆 Победа!" : "💀 Поражение.").append("\n\n");

        appendRounds(text, report.result(), true);
        text.append('\n');
        appendRewards(text, report.rewards());
        text.append("\n🎯 Награждаемых боёв сегодня: ")
                .append(report.dailyRewardsUsed())
                .append('/')
                .append(report.dailyRewardsLimit());

        if (report.pvp() && hasRewards(report.opponentRewards())) {
            text.append("\n\n👤 Соперник: ");
            appendRewardsInline(text, report.opponentRewards());
        }

        return new Message(text.toString());
    }

    /**
     * Формирует уведомление защищающемуся о PvP-бое.
     *
     * @param report отчёт о бое
     * @return сообщение с результатом
     */
    public Message renderDefense(@NotNull BattleReport report) {
        Objects.requireNonNull(report, "Battle report must not be null");

        StringBuilder text = new StringBuilder("⚔️ На тебя напали!\n\n");
        text.append(!report.playerWon() ? "🏆 Победа!" : "💀 Поражение.").append("\n\n");

        appendRounds(text, report.result(), false);
        text.append('\n');
        appendRewards(text, report.opponentRewards());

        return new Message(text.toString());
    }

    /**
     * Формирует рейтинговую таблицу и место игрока.
     *
     * @param top   верхняя часть рейтинга
     * @param place место игрока
     * @return сообщение с рейтингом
     */
    public Message renderTop(@NotNull List<TopPlayer> top, @NotNull TopPlayer place) {
        Objects.requireNonNull(top, "Top players must not be null");
        Objects.requireNonNull(place, "Player place must not be null");

        StringBuilder text = new StringBuilder("🏆 Топ игроков:");
        if (top.isEmpty()) {
            text.append("\n\nПока пусто.");
        } else {
            for (TopPlayer player : top) {
                text.append('\n')
                        .append(player.place())
                        .append(". ")
                        .append(player.name())
                        .append(" — ")
                        .append(player.rating());
            }
        }
        text.append("\n\nТвоё место: #")
                .append(place.place())
                .append(" — ")
                .append(place.name())
                .append(" (")
                .append(place.rating())
                .append(')');
        return new Message(text.toString());
    }

    private void appendRounds(StringBuilder text, BattleResult result, boolean playerIsAttacker) {
        for (BattleRound round : result.rounds()) {
            boolean won = playerIsAttacker
                    ? round.winner() == BattleSide.ATTACKER
                    : round.winner() == BattleSide.DEFENDER;
            text.append(round.slot())
                    .append(". ")
                    .append(card(round.attacker()))
                    .append(" vs ")
                    .append(card(round.defender()));
            if (!playerIsAttacker) {
                text.append(" (ты)");
            }
            text.append(" — ").append(won ? "✅" : "❌").append('\n');
        }
    }

    private void appendRewards(StringBuilder text, BattleRewards rewards) {
        text.append("💰 Награда: ");
        if (rewards.gems() > 0) {
            text.append('+');
        }
        text.append(rewards.gems()).append(' ').append(currencyEmoji);
        if (rewards.dailyLimitReached()) {
            text.append(" (суточный лимит исчерпан)");
        }
        text.append("\n📈 Рейтинг: ").append(signed(rewards.ratingDelta()));
    }

    private void appendRewardsInline(StringBuilder text, BattleRewards rewards) {
        text.append("+").append(rewards.gems()).append(' ').append(currencyEmoji)
                .append(", рейтинг ").append(signed(rewards.ratingDelta()));
    }

    private boolean hasRewards(BattleRewards rewards) {
        return rewards.gems() > 0 || rewards.ratingDelta() != 0;
    }

    private String card(Hero hero) {
        return heroRenderer.emoji(hero.rarity()) + " " + hero.name();
    }

    private String signed(int value) {
        return value > 0 ? "+" + value : Integer.toString(value);
    }
}
