package com.avengers.cardgame.service;

import com.avengers.cardgame.config.BattleConfig;
import com.avengers.cardgame.config.BotLevelConfig;
import com.avengers.cardgame.dto.BattleReport;
import com.avengers.cardgame.exception.BattleCooldownException;
import com.avengers.cardgame.exception.DeckIncompleteException;
import com.avengers.cardgame.exception.OpponentUnavailableException;
import com.avengers.cardgame.fakes.InMemoryBattleHistoryRepository;
import com.avengers.cardgame.fakes.InMemoryHeroRepository;
import com.avengers.cardgame.fakes.InMemoryUserRepository;
import com.avengers.cardgame.fakes.ScriptedRandom;
import com.avengers.cardgame.model.BattleHistoryEntry;
import com.avengers.cardgame.model.BattleOpponent;
import com.avengers.cardgame.model.BattleResult;
import com.avengers.cardgame.model.BattleRewards;
import com.avengers.cardgame.model.BattleRound;
import com.avengers.cardgame.model.BattleSide;
import com.avengers.cardgame.model.BotBattleSettlement;
import com.avengers.cardgame.model.Deck;
import com.avengers.cardgame.model.Hero;
import com.avengers.cardgame.model.HeroRarity;
import com.avengers.cardgame.model.PlayerBattleState;
import com.avengers.cardgame.model.PlayerName;
import com.avengers.cardgame.model.PvpSettlement;
import com.avengers.cardgame.model.TestUser;
import com.avengers.cardgame.model.TopPlayer;
import com.avengers.cardgame.model.UserCard;
import com.avengers.cardgame.notification.BattleNotifier;
import com.avengers.cardgame.repository.BattleRepository;
import com.avengers.cardgame.service.impl.BattleDayProvider;
import com.avengers.cardgame.service.impl.BattleDeckLoader;
import com.avengers.cardgame.service.impl.BattleGuard;
import com.avengers.cardgame.service.impl.BattleReportFactory;
import com.avengers.cardgame.service.impl.BattleServiceImpl;
import com.avengers.cardgame.service.impl.BotDeckFactory;
import com.avengers.cardgame.service.impl.HeroServiceImpl;
import com.avengers.cardgame.service.impl.UserServiceImpl;
import org.jetbrains.annotations.NotNull;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Тесты для {@link BattleServiceImpl}.
 */
class BattleServiceTest {

    private static final long USER_ID = 1L;
    private static final long DEFENDER_ID = 2L;
    private static final LocalDate BATTLE_DAY = LocalDate.of(2026, 1, 1);
    private static final LocalDateTime NOW = LocalDateTime.of(2026, 1, 1, 12, 0);

    private final Hero first = new Hero(1L, "First", HeroRarity.COMMON, 10, 10, 10, "");
    private final Hero second = new Hero(2L, "Second", HeroRarity.COMMON, 10, 10, 10, "");
    private final Hero third = new Hero(3L, "Third", HeroRarity.COMMON, 10, 10, 10, "");

    private FakeBattleRepository battleRepository;
    private InMemoryBattleHistoryRepository historyRepository;
    private FakeDeckService deckService;
    private FakeBattleEngine battleEngine;
    private FakeBattleNotifier notifier;
    private BattleServiceImpl service;
    private BattleConfig config;

    @BeforeEach
    void setUp() throws Exception {
        InMemoryUserRepository users = new InMemoryUserRepository();
        users.save(TestUser.of(DEFENDER_ID, PlayerName.of("Defender"), null,
                0, 0, 0, NOW, NOW));
        InMemoryHeroRepository heroes = new InMemoryHeroRepository();
        heroes.save(first);
        heroes.save(second);
        heroes.save(third);
        HeroService heroService = new HeroServiceImpl(heroes,
                new ScriptedRandom(0, 0, 0));
        UserService userService = new UserServiceImpl(users);
        battleRepository = new FakeBattleRepository();
        historyRepository = new InMemoryBattleHistoryRepository();
        deckService = new FakeDeckService();
        battleEngine = new FakeBattleEngine();
        FakeBattleRewardsPolicy rewardsPolicy = new FakeBattleRewardsPolicy();
        notifier = new FakeBattleNotifier();
        config = BattleConfig.defaults();
        Clock clock = Clock.fixed(Instant.parse("2026-01-01T12:00:00Z"), ZoneOffset.UTC);
        service = new BattleServiceImpl(
                battleRepository,
                historyRepository,
                new BattleDeckLoader(deckService, heroes),
                userService,
                battleEngine,
                new BotDeckFactory(heroService, new ScriptedRandom(0, 0, 0)),
                rewardsPolicy,
                notifier,
                new BattleReportFactory(
                        config.dailyPvpRewardLimit(), config.dailyBotRewardLimit()),
                new BattleDayProvider(config.dayStartHour(), clock),
                new BattleGuard(),
                config.initialRating(),
                config.dailyBotRewardLimit(),
                config.battleCooldownSeconds(),
                config.antiFarmCooldownSeconds(),
                clock,
                new ScriptedRandom(0, 0, 0));
    }

    @Test
    @DisplayName("Возвращает состояние с начальным рейтингом и игровым днём")
    void returnsInitialState() {
        PlayerBattleState state = service.getState(USER_ID);

        Assertions.assertEquals(config.initialRating(), state.rating());
        Assertions.assertEquals(BATTLE_DAY, state.battleDay());
    }

    @Test
    @DisplayName("Не принимает неположительный лимит топа")
    void rejectsNonPositiveTopLimit() {
        Assertions.assertThrows(IllegalArgumentException.class,
                () -> service.getTop(0));
    }

    @Test
    @DisplayName("Не запускает бой с неполной колодой")
    void rejectsIncompleteDeck() {
        Assertions.assertThrows(DeckIncompleteException.class,
                () -> service.previewBot(USER_ID, botLevel()));
    }

    @Test
    @DisplayName("Показывает условия боя с ботом")
    void showsBotPreview() throws Exception {
        completeDeck(USER_ID);
        battleRepository.setState(new PlayerBattleState(
                USER_ID, 1000, 0, 0, BATTLE_DAY, 0, 2));

        BotBattlePreview preview = service.previewBot(USER_ID, botLevel());

        Assertions.assertEquals(10, preview.winGems());
        Assertions.assertEquals(2, preview.dailyWinsUsed());
        Assertions.assertEquals(config.dailyBotRewardLimit(), preview.dailyWinsLimit());
    }

    @Test
    @DisplayName("Проводит бой с ботом и применяет итог")
    void battlesBot() throws Exception {
        completeDeck(USER_ID);
        battleEngine.winner = BattleSide.ATTACKER;

        BattleReport report = service.battleBot(USER_ID, botLevel());

        Assertions.assertFalse(report.pvp());
        Assertions.assertTrue(report.playerWon());
        Assertions.assertEquals(0, report.opponent().userId());
        Assertions.assertEquals(10, report.rewards().gems());
        Assertions.assertEquals(1, report.dailyRewardsUsed());
        Assertions.assertNotNull(battleRepository.botSettlement);
        Assertions.assertTrue(notifier.reports.isEmpty());
        Assertions.assertEquals(1, historyRepository.entries().size());
        Assertions.assertTrue(historyRepository.entries().getFirst().bot());
        Assertions.assertNull(historyRepository.entries().getFirst().defenderId());
        Assertions.assertEquals(3, historyRepository.entries().getFirst().defenderDeck().size());
    }

    @Test
    @DisplayName("Проводит PvP-бой и уведомляет защищающегося")
    void battlesPvp() throws Exception {
        completeDeck(USER_ID);
        completeDeck(DEFENDER_ID);
        battleEngine.winner = BattleSide.ATTACKER;

        BattleReport report = service.battle(USER_ID, DEFENDER_ID);

        Assertions.assertTrue(report.pvp());
        Assertions.assertTrue(report.playerWon());
        Assertions.assertEquals(DEFENDER_ID, report.opponent().userId());
        Assertions.assertEquals("Defender", report.opponent().name());
        Assertions.assertNotNull(battleRepository.pvpSettlement);
        Assertions.assertEquals(DEFENDER_ID, notifier.defenderId);
        Assertions.assertNotNull(notifier.report);
        Assertions.assertEquals(1, historyRepository.entries().size());
        Assertions.assertFalse(historyRepository.entries().getFirst().bot());
        Assertions.assertEquals(DEFENDER_ID, historyRepository.entries().getFirst().defenderId());
    }

    @Test
    @DisplayName("Не находит случайного соперника, если список пуст")
    void rejectsMissingRandomOpponent() {
        Assertions.assertThrows(OpponentUnavailableException.class,
                () -> service.battleRandom(USER_ID));
    }

    @Test
    @DisplayName("Проводит бой со случайным соперником")
    void battlesRandomOpponent() throws Exception {
        completeDeck(USER_ID);
        completeDeck(DEFENDER_ID);
        battleRepository.opponents = List.of(
                new BattleOpponent(DEFENDER_ID, "Defender", 1000));
        battleEngine.winner = BattleSide.DEFENDER;

        BattleReport report = service.battleRandom(USER_ID);

        Assertions.assertEquals(DEFENDER_ID, report.opponent().userId());
        Assertions.assertFalse(report.playerWon());
        Assertions.assertNotNull(battleRepository.pvpSettlement);
    }

    @Test
    @DisplayName("Не даёт начать второй бой во время кулдауна")
    void rejectsBattleDuringCooldown() throws Exception {
        completeDeck(USER_ID);
        service.battleBot(USER_ID, botLevel());

        Assertions.assertThrows(BattleCooldownException.class,
                () -> service.battleBot(USER_ID, botLevel()));
    }

    @Test
    @DisplayName("Не начисляет награды за повторный бой с тем же соперником в течение часа")
    void blocksRewardsForRecentOpponent() throws Exception {
        completeDeck(USER_ID);
        completeDeck(DEFENDER_ID);
        historyRepository.record(recentRewardedBattle());
        battleEngine.winner = BattleSide.ATTACKER;

        BattleReport report = service.battle(USER_ID, DEFENDER_ID);

        Assertions.assertEquals(0, report.rewards().gems());
        Assertions.assertEquals(0, report.rewards().ratingDelta());
        Assertions.assertEquals(0, report.opponentRewards().gems());
        Assertions.assertFalse(battleRepository.pvpSettlement.countsTowardDailyLimit());
        Assertions.assertEquals(0, report.dailyRewardsUsed());
        Assertions.assertEquals(2, historyRepository.entries().size());
        Assertions.assertFalse(historyRepository.entries().getLast().rewarded());
    }

    @Test
    @DisplayName("Исключает соперника с недавней наградой из случайного выбора")
    void excludesRecentOpponentFromRandomBattle() {
        historyRepository.record(recentRewardedBattle());
        battleRepository.opponents = List.of(
                new BattleOpponent(DEFENDER_ID, "Defender", 1000));

        Assertions.assertThrows(OpponentUnavailableException.class,
                () -> service.battleRandom(USER_ID));
    }

    private BattleHistoryEntry recentRewardedBattle() {
        return new BattleHistoryEntry(
                USER_ID,
                DEFENDER_ID,
                false,
                "Defender",
                BATTLE_DAY,
                Instant.parse("2026-01-01T11:55:00Z"),
                true,
                new BattleRewards(100, 25, false),
                BattleRewards.none(),
                List.of(first, second, third),
                List.of(first, second, third));
    }

    private BotLevelConfig botLevel() {
        return new BotLevelConfig("Bot", HeroRarity.COMMON, HeroRarity.COMMON, 10, 0);
    }

    private void completeDeck(long userId) {
        deckService.decks.put(userId, new Deck(userId, List.of(
                Optional.of(first.id()),
                Optional.of(second.id()),
                Optional.of(third.id()))));
    }

    private static final class FakeDeckService implements DeckService {

        private final Map<Long, Deck> decks = new HashMap<>();

        @Override
        public @NotNull Deck getDeck(long userId) {
            return decks.getOrDefault(userId, Deck.empty(userId));
        }

        @Override
        public @NotNull Deck setSlot(long userId, int slot, long heroId) {
            throw new UnsupportedOperationException("Not used in battle tests");
        }

        @Override
        public @NotNull Deck clearSlot(long userId, int slot) {
            throw new UnsupportedOperationException("Not used in battle tests");
        }

        @Override
        public @NotNull List<UserCard> getAvailableCards(long userId) {
            return List.of();
        }
    }

    private static final class FakeBattleEngine implements BattleEngine {

        private BattleSide winner = BattleSide.ATTACKER;

        @Override
        public @NotNull BattleResult fight(
                @NotNull List<Hero> attackerDeck,
                @NotNull List<Hero> defenderDeck
        ) {
            List<BattleRound> rounds = new ArrayList<>();
            for (int index = 0; index < Deck.SLOT_COUNT; index++) {
                rounds.add(new BattleRound(
                        index + 1,
                        attackerDeck.get(index),
                        defenderDeck.get(index),
                        winner));
            }
            return new BattleResult(rounds);
        }
    }

    private static final class FakeBattleRewardsPolicy implements BattleRewardsPolicy {

        @Override
        public @NotNull PvpSettlement settlePvp(
                @NotNull PlayerBattleState attacker,
                @NotNull PlayerBattleState defender,
                boolean attackerWon,
                @NotNull LocalDate battleDay
        ) {
            return new PvpSettlement(
                    attacker.userId(),
                    defender.userId(),
                    attackerWon,
                    new BattleRewards(attackerWon ? 100 : 20, attackerWon ? 25 : -15, false),
                    new BattleRewards(attackerWon ? 0 : 30, attackerWon ? 0 : 10, false),
                    battleDay,
                    1000);
        }

        @Override
        public @NotNull BotBattleSettlement settleBot(
                @NotNull PlayerBattleState playerState,
                @NotNull BotLevelConfig level,
                boolean playerWon,
                @NotNull LocalDate battleDay
        ) {
            return new BotBattleSettlement(
                    playerState.userId(),
                    playerWon,
                    new BattleRewards(playerWon ? level.winGems() : 0, 0, false),
                    battleDay,
                    1000);
        }
    }

    private static final class FakeBattleNotifier implements BattleNotifier {

        private long defenderId;
        private BattleReport report;
        private final List<BattleReport> reports = new ArrayList<>();

        @Override
        public void notifyDefender(long defenderId, @NotNull BattleReport report) {
            this.defenderId = defenderId;
            this.report = report;
            this.reports.add(report);
        }
    }

    private static final class FakeBattleRepository implements BattleRepository {

        private final Map<Long, PlayerBattleState> states = new HashMap<>();
        private List<BattleOpponent> opponents = List.of();
        private final List<TopPlayer> top = List.of();
        private PvpSettlement pvpSettlement;
        private BotBattleSettlement botSettlement;

        void setState(PlayerBattleState state) {
            states.put(state.userId(), state);
        }

        @Override
        public @NotNull PlayerBattleState getState(
                long userId,
                int initialRating,
                @NotNull LocalDate battleDay
        ) {
            return states.getOrDefault(userId, new PlayerBattleState(
                    userId, initialRating, 0, 0, battleDay, 0, 0));
        }

        @Override
        public @NotNull List<BattleOpponent> findOpponents(long userId, int initialRating) {
            return opponents;
        }

        @Override
        public @NotNull List<TopPlayer> findTop(int limit, int initialRating) {
            return top;
        }

        @Override
        public @NotNull TopPlayer findPlayerPlace(long userId, int initialRating) {
            return new TopPlayer(1, userId, "Player", initialRating);
        }

        @Override
        public void apply(@NotNull PvpSettlement settlement) {
            this.pvpSettlement = settlement;
        }

        @Override
        public void apply(@NotNull BotBattleSettlement settlement) {
            this.botSettlement = settlement;
        }
    }
}
