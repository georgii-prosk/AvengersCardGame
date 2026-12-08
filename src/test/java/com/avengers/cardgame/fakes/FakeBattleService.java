package com.avengers.cardgame.fakes;

import com.avengers.cardgame.config.BotLevelConfig;
import com.avengers.cardgame.exception.UserNotFoundException;
import com.avengers.cardgame.model.BattleOpponent;
import com.avengers.cardgame.model.PlayerBattleState;
import com.avengers.cardgame.model.TopPlayer;
import com.avengers.cardgame.dto.BattleReport;
import com.avengers.cardgame.service.BattleService;
import com.avengers.cardgame.service.BotBattlePreview;
import org.jetbrains.annotations.NotNull;

import java.time.LocalDate;
import java.util.List;
import java.util.Objects;

/**
 * Сервис боёв для тестов команд.
 */
public class FakeBattleService implements BattleService {

    public PlayerBattleState state;
    public List<BattleOpponent> opponents = List.of();
    public List<TopPlayer> top = List.of();
    public TopPlayer place;
    public BattleReport pvpReport;
    public BattleReport botReport;
    public final int dailyBotLimit = 5;
    public int randomBattles;
    public long foughtOpponentId;
    public BotLevelConfig foughtBotLevel;

    public FakeBattleService(long userId) {
        state = new PlayerBattleState(
                userId, 1000, 0, 0, LocalDate.of(2026, 1, 1), 0, 0);
    }

    @Override
    public @NotNull PlayerBattleState getState(long userId) {
        return state;
    }

    @Override
    public @NotNull List<BattleOpponent> findOpponents(long userId) {
        return opponents;
    }

    @Override
    public @NotNull List<TopPlayer> getTop(int limit) {
        return top;
    }

    @Override
    public @NotNull TopPlayer getPlayerPlace(long userId) throws UserNotFoundException {
        if (place == null) {
            throw new UserNotFoundException(userId);
        }
        return place;
    }

    @Override
    public @NotNull BotBattlePreview previewBot(long userId, @NotNull BotLevelConfig level) {
        return new BotBattlePreview(
                level, level.winGems(), state.botWinsToday(), dailyBotLimit);
    }

    @Override
    public @NotNull BattleReport battleBot(long userId, @NotNull BotLevelConfig level) {
        foughtBotLevel = level;
        return Objects.requireNonNull(botReport, "Bot report is not configured");
    }

    @Override
    public @NotNull BattleReport battleRandom(long userId) {
        randomBattles++;
        return Objects.requireNonNull(pvpReport, "PvP report is not configured");
    }

    @Override
    public @NotNull BattleReport battle(long userId, long opponentId) {
        foughtOpponentId = opponentId;
        return Objects.requireNonNull(pvpReport, "PvP report is not configured");
    }
}
