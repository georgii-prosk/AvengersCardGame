package com.avengers.cardgame.service.impl;

import com.avengers.cardgame.config.BotLevelConfig;
import com.avengers.cardgame.exception.BattleCooldownException;
import com.avengers.cardgame.exception.BattleInProgressException;
import com.avengers.cardgame.exception.DeckIncompleteException;
import com.avengers.cardgame.exception.OpponentUnavailableException;
import com.avengers.cardgame.exception.UserNotFoundException;
import com.avengers.cardgame.model.BattleHistoryEntry;
import com.avengers.cardgame.model.BattleOpponent;
import com.avengers.cardgame.model.BattleResult;
import com.avengers.cardgame.model.BattleRewards;
import com.avengers.cardgame.model.BattleSide;
import com.avengers.cardgame.model.BotBattleSettlement;
import com.avengers.cardgame.model.Hero;
import com.avengers.cardgame.model.PlayerBattleState;
import com.avengers.cardgame.model.PvpSettlement;
import com.avengers.cardgame.model.TopPlayer;
import com.avengers.cardgame.model.User;
import com.avengers.cardgame.notification.BattleNotifier;
import com.avengers.cardgame.repository.BattleHistoryRepository;
import com.avengers.cardgame.repository.BattleRepository;
import com.avengers.cardgame.service.BattleEngine;
import com.avengers.cardgame.dto.BattleReport;
import com.avengers.cardgame.service.BattleRewardsPolicy;
import com.avengers.cardgame.service.BattleService;
import com.avengers.cardgame.service.BotBattlePreview;
import com.avengers.cardgame.service.UserService;
import org.jetbrains.annotations.NotNull;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Random;

/**
 * Реализация {@link BattleService}.
 */
public class BattleServiceImpl implements BattleService {

    private final Logger log = LoggerFactory.getLogger(getClass());

    private final BattleRepository battleRepository;
    private final BattleHistoryRepository historyRepository;
    private final BattleDeckLoader deckLoader;
    private final UserService userService;
    private final BattleEngine battleEngine;
    private final BotDeckFactory botDeckFactory;
    private final BattleRewardsPolicy rewardsPolicy;
    private final BattleNotifier notifier;
    private final BattleReportFactory reportFactory;
    private final BattleDayProvider dayProvider;
    private final BattleGuard guard;
    private final int initialRating;
    private final int dailyBotRewardLimit;
    private final int battleCooldownSeconds;
    private final int antiFarmCooldownSeconds;
    private final Clock clock;
    private final Random random;

    /**
     * @param battleRepository       репозиторий боёв
     * @param historyRepository      репозиторий истории боёв
     * @param deckLoader             загрузчик колод
     * @param userService            сервис пользователей
     * @param battleEngine           движок боя
     * @param botDeckFactory         фабрика колод ботов
     * @param rewardsPolicy          политика наград
     * @param notifier               уведомитель защищающегося
     * @param reportFactory          фабрика отчётов
     * @param dayProvider            поставщик игровых суток
     * @param guard                  защита от параллельных боёв игрока
     * @param initialRating          рейтинг нового игрока
     * @param dailyBotRewardLimit    суточный лимит награждаемых побед над ботами
     * @param battleCooldownSeconds  кулдаун между боями в секундах
     * @param antiFarmCooldownSeconds окно защиты от фарма одного соперника в секундах
     * @param clock                  источник времени
     * @param random                 источник случайности
     */
    public BattleServiceImpl(
            BattleRepository battleRepository,
            BattleHistoryRepository historyRepository,
            BattleDeckLoader deckLoader,
            UserService userService,
            BattleEngine battleEngine,
            BotDeckFactory botDeckFactory,
            BattleRewardsPolicy rewardsPolicy,
            BattleNotifier notifier,
            BattleReportFactory reportFactory,
            BattleDayProvider dayProvider,
            BattleGuard guard,
            int initialRating,
            int dailyBotRewardLimit,
            int battleCooldownSeconds,
            int antiFarmCooldownSeconds,
            Clock clock,
            Random random
    ) {
        this.battleRepository = Objects.requireNonNull(battleRepository,
                "Battle repository must not be null");
        this.historyRepository = Objects.requireNonNull(historyRepository,
                "Battle history repository must not be null");
        this.deckLoader = Objects.requireNonNull(deckLoader, "Deck loader must not be null");
        this.userService = Objects.requireNonNull(userService, "User service must not be null");
        this.battleEngine = Objects.requireNonNull(battleEngine, "Battle engine must not be null");
        this.botDeckFactory = Objects.requireNonNull(botDeckFactory,
                "Bot deck factory must not be null");
        this.rewardsPolicy = Objects.requireNonNull(rewardsPolicy,
                "Battle rewards policy must not be null");
        this.notifier = Objects.requireNonNull(notifier, "Battle notifier must not be null");
        this.reportFactory = Objects.requireNonNull(reportFactory,
                "Battle report factory must not be null");
        this.dayProvider = Objects.requireNonNull(dayProvider,
                "Battle day provider must not be null");
        this.guard = Objects.requireNonNull(guard, "Battle guard must not be null");
        if (initialRating < 0) {
            throw new IllegalArgumentException("Initial rating must be non-negative");
        }
        if (dailyBotRewardLimit < 0) {
            throw new IllegalArgumentException("Daily bot reward limit must be non-negative");
        }
        if (battleCooldownSeconds < 0) {
            throw new IllegalArgumentException("Battle cooldown must be non-negative");
        }
        if (antiFarmCooldownSeconds < 0) {
            throw new IllegalArgumentException("Anti-farm cooldown must be non-negative");
        }
        this.initialRating = initialRating;
        this.dailyBotRewardLimit = dailyBotRewardLimit;
        this.battleCooldownSeconds = battleCooldownSeconds;
        this.antiFarmCooldownSeconds = antiFarmCooldownSeconds;
        this.clock = Objects.requireNonNull(clock, "Clock must not be null");
        this.random = Objects.requireNonNull(random, "Random must not be null");
    }

    @Override
    public @NotNull PlayerBattleState getState(long userId) {
        return battleRepository.getState(userId, initialRating, dayProvider.currentDay());
    }

    @Override
    public @NotNull List<BattleOpponent> findOpponents(long userId) {
        return battleRepository.findOpponents(userId, initialRating);
    }

    @Override
    public @NotNull List<TopPlayer> getTop(int limit) {
        if (limit <= 0) {
            throw new IllegalArgumentException("Top limit must be positive");
        }
        return battleRepository.findTop(limit, initialRating);
    }

    @Override
    public @NotNull TopPlayer getPlayerPlace(long userId) throws UserNotFoundException {
        return battleRepository.findPlayerPlace(userId, initialRating);
    }

    @Override
    public @NotNull BotBattlePreview previewBot(long userId, @NotNull BotLevelConfig level)
            throws DeckIncompleteException {
        Objects.requireNonNull(level, "Bot level must not be null");
        deckLoader.ensureComplete(userId);
        PlayerBattleState state = getState(userId);
        return new BotBattlePreview(
                level,
                level.winGems(),
                state.botWinsToday(),
                dailyBotRewardLimit
        );
    }

    @Override
    public @NotNull BattleReport battleBot(long userId, @NotNull BotLevelConfig level)
            throws DeckIncompleteException, BattleInProgressException,
            BattleCooldownException, UserNotFoundException {
        Objects.requireNonNull(level, "Bot level must not be null");
        guard.begin(userId);
        try {
            ensureCooldown(userId);
            List<Hero> playerDeck = deckLoader.attackerDeck(userId);
            List<Hero> botDeck = botDeckFactory.create(level);
            BattleResult result = battleEngine.fight(playerDeck, botDeck);

            LocalDate day = dayProvider.currentDay();
            PlayerBattleState state = battleRepository.getState(userId, initialRating, day);
            BotBattleSettlement settlement = rewardsPolicy.settleBot(
                    state, level, result.winner() == BattleSide.ATTACKER, day);
            battleRepository.apply(settlement);
            historyRepository.record(new BattleHistoryEntry(
                    userId,
                    null,
                    true,
                    level.name(),
                    day,
                    clock.instant(),
                    settlement.playerWon(),
                    settlement.rewards(),
                    BattleRewards.none(),
                    playerDeck,
                    botDeck));

            return reportFactory.bot(level, result, settlement, state);
        } finally {
            guard.end(userId);
        }
    }

    @Override
    public @NotNull BattleReport battleRandom(long userId)
            throws DeckIncompleteException, OpponentUnavailableException,
            BattleInProgressException, BattleCooldownException, UserNotFoundException {
        List<BattleOpponent> opponents = findOpponents(userId);
        if (antiFarmCooldownSeconds > 0) {
            Instant since = clock.instant().minusSeconds(antiFarmCooldownSeconds);
            opponents = opponents.stream()
                    .filter(opponent -> !historyRepository.hasRecentRewardedBattle(
                            userId, opponent.userId(), since))
                    .toList();
        }
        if (opponents.isEmpty()) {
            throw new OpponentUnavailableException();
        }
        BattleOpponent opponent = opponents.get(random.nextInt(opponents.size()));
        return battle(userId, opponent.userId());
    }

    @Override
    public @NotNull BattleReport battle(long userId, long opponentId)
            throws DeckIncompleteException, OpponentUnavailableException,
            BattleInProgressException, BattleCooldownException, UserNotFoundException {
        if (userId == opponentId) {
            throw new OpponentUnavailableException(opponentId);
        }
        guard.begin(userId);
        try {
            ensureCooldown(userId);
            List<Hero> attackerDeck = deckLoader.attackerDeck(userId);
            List<Hero> defenderDeck = deckLoader.defenderDeck(opponentId);
            BattleResult result = battleEngine.fight(attackerDeck, defenderDeck);
            User defender = defenderUser(opponentId);

            LocalDate day = dayProvider.currentDay();
            PlayerBattleState attackerState = battleRepository.getState(
                    userId, initialRating, day);
            PlayerBattleState defenderState = battleRepository.getState(
                    opponentId, initialRating, day);
            PvpSettlement settlement = rewardsPolicy.settlePvp(
                    attackerState, defenderState, result.winner() == BattleSide.ATTACKER, day);

            Instant occurredAt = clock.instant();
            if (antiFarmCooldownSeconds > 0
                    && historyRepository.hasRecentRewardedBattle(
                    userId, opponentId,
                    occurredAt.minusSeconds(antiFarmCooldownSeconds))) {
                settlement = withoutRewards(settlement);
            }
            battleRepository.apply(settlement);

            historyRepository.record(new BattleHistoryEntry(
                    userId,
                    opponentId,
                    false,
                    defender.playerName().value(),
                    day,
                    occurredAt,
                    settlement.attackerWon(),
                    settlement.attackerRewards(),
                    settlement.defenderRewards(),
                    attackerDeck,
                    defenderDeck));

            BattleReport report = reportFactory.pvp(
                    new BattleOpponent(opponentId, defender.playerName().value(),
                            defenderState.rating()),
                    result,
                    settlement,
                    attackerState);
            notifyDefender(opponentId, report);
            return report;
        } finally {
            guard.end(userId);
        }
    }

    /**
     * Проверяет кулдаун между боями игрока.
     *
     * @param userId идентификатор игрока
     * @throws BattleCooldownException если кулдаун ещё не истёк
     */
    private void ensureCooldown(long userId) throws BattleCooldownException {
        if (battleCooldownSeconds == 0) {
            return;
        }
        Instant now = clock.instant();
        Optional<Instant> lastBattleAt = historyRepository.findLastBattleAt(userId);
        if (lastBattleAt.isEmpty()) {
            return;
        }
        Instant availableAt = lastBattleAt.get().plusSeconds(battleCooldownSeconds);
        if (availableAt.isAfter(now)) {
            throw new BattleCooldownException(
                    userId, Duration.between(now, availableAt));
        }
    }

    /**
     * Убирает награды и изменение рейтинга из итога боя.
     *
     * @param settlement исходный итог
     * @return итог без наград
     */
    private PvpSettlement withoutRewards(PvpSettlement settlement) {
        return new PvpSettlement(
                settlement.attackerId(),
                settlement.defenderId(),
                settlement.attackerWon(),
                BattleRewards.none(),
                BattleRewards.none(),
                settlement.battleDay(),
                settlement.initialRating(),
                false);
    }

    private User defenderUser(long opponentId) throws OpponentUnavailableException {
        try {
            return userService.getByUserId(opponentId);
        } catch (UserNotFoundException exception) {
            throw new OpponentUnavailableException(opponentId);
        }
    }

    private void notifyDefender(long defenderId, BattleReport report) {
        try {
            notifier.notifyDefender(defenderId, report);
        } catch (RuntimeException exception) {
            log.warn("Failed to notify battle defender {}", defenderId, exception);
        }
    }
}
