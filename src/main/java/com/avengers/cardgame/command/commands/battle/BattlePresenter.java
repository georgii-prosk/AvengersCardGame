package com.avengers.cardgame.command.commands.battle;

import com.avengers.cardgame.command.CommandRuntime;
import com.avengers.cardgame.config.BotLevelConfig;
import com.avengers.cardgame.messaging.Button;
import com.avengers.cardgame.messaging.Message;
import com.avengers.cardgame.messaging.Outgoing;
import com.avengers.cardgame.model.BattleOpponent;
import com.avengers.cardgame.model.PlayerBattleState;
import com.avengers.cardgame.presentation.BattleRenderer;
import com.avengers.cardgame.presentation.HeroRenderer;
import com.avengers.cardgame.dto.BattleReport;
import com.avengers.cardgame.service.BattleService;
import com.avengers.cardgame.service.BotBattlePreview;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * Формирует сообщения сценария боёв.
 */
public final class BattlePresenter {

    private static final int OPPONENTS_PAGE_SIZE = 5;
    private static final String BACK_TO_MENU = "◀️ В меню";
    private static final String PREVIOUS_PAGE = "◀️ Назад";
    private static final String NEXT_PAGE = "Вперёд ▶️";

    private final BattleService battleService;
    private final List<BotLevelConfig> botLevels;
    private final BattleRenderer renderer;
    private final HeroRenderer heroRenderer = new HeroRenderer();
    private final String currencyEmoji;
    private final int dailyBotRewardLimit;

    /**
     * @param battleService        сервис боёв
     * @param botLevels            настроенные уровни ботов
     * @param renderer             рендерер отчётов
     * @param currencyEmoji        эмодзи валюты
     * @param dailyBotRewardLimit  суточный лимит награждаемых побед над ботами
     */
    public BattlePresenter(
            BattleService battleService,
            @NotNull List<BotLevelConfig> botLevels,
            @NotNull BattleRenderer renderer,
            @NotNull String currencyEmoji,
            int dailyBotRewardLimit
    ) {
        this.battleService = Objects.requireNonNull(battleService,
                "Battle service must not be null");
        this.botLevels = List.copyOf(Objects.requireNonNull(botLevels,
                "Bot levels must not be null"));
        this.renderer = Objects.requireNonNull(renderer, "Battle renderer must not be null");
        this.currencyEmoji = Objects.requireNonNull(currencyEmoji,
                "Currency emoji must not be null");
        if (dailyBotRewardLimit < 0) {
            throw new IllegalArgumentException("Daily bot reward limit must be non-negative");
        }
        this.dailyBotRewardLimit = dailyBotRewardLimit;
    }

    /**
     * Показывает главное меню боёв.
     *
     * @param userId  идентификатор игрока
     * @param runtime контекст выполнения
     * @return сообщение меню
     */
    public List<Outgoing> menu(long userId, CommandRuntime runtime) {
        PlayerBattleState state = battleService.getState(userId);
        String text = """
                ⚔️ Арена

                Твой рейтинг: %d
                Побед: %d | Поражений: %d
                PvP-атак сегодня: %d
                Побед над ботами сегодня: %d

                Выбери действие:""".formatted(
                state.rating(),
                state.wins(),
                state.losses(),
                state.attacksToday(),
                state.botWinsToday());

        List<List<Button>> rows = List.of(
                List.of(new Button("🎲 Случайный PvP",
                        runtime.callbacks().callback("random"))),
                List.of(new Button("👥 Выбрать соперника",
                        runtime.callbacks().callback("opponents"))),
                List.of(new Button("🤖 Бой с ботом",
                        runtime.callbacks().callback("bot_levels")))
        );
        return List.of(new Outgoing(runtime.chatId(), new Message(text, rows)));
    }

    /**
     * Показывает список доступных соперников.
     *
     * @param userId  идентификатор игрока
     * @param page    запрошенная страница
     * @param runtime контекст выполнения
     * @return сообщение со списком
     */
    public List<Outgoing> opponents(long userId, int page, CommandRuntime runtime) {
        List<BattleOpponent> opponents = battleService.findOpponents(userId);
        List<List<Button>> rows = new ArrayList<>();

        if (opponents.isEmpty()) {
            rows.add(List.of(new Button(BACK_TO_MENU, runtime.callbacks().callback("back"))));
            return List.of(new Outgoing(runtime.chatId(), new Message(
                    "Сейчас нет соперников с полной колодой.", rows)));
        }

        int totalPages = (opponents.size() + OPPONENTS_PAGE_SIZE - 1) / OPPONENTS_PAGE_SIZE;
        int currentPage = Math.clamp(page, 1, totalPages);
        int from = (currentPage - 1) * OPPONENTS_PAGE_SIZE;
        List<BattleOpponent> pageOpponents = opponents.subList(
                from, Math.min(from + OPPONENTS_PAGE_SIZE, opponents.size()));

        StringBuilder text = new StringBuilder("👥 Соперники (страница %d/%d):"
                .formatted(currentPage, totalPages));
        for (BattleOpponent opponent : pageOpponents) {
            text.append("\n• ").append(opponent.name())
                    .append(" — ").append(opponent.rating());
            rows.add(List.of(new Button(
                    opponent.name() + " (" + opponent.rating() + ")",
                    runtime.callbacks().callback(
                            "opponent", Long.toString(opponent.userId())))));
        }

        List<Button> navigation = new ArrayList<>();
        if (currentPage > 1) {
            navigation.add(new Button(PREVIOUS_PAGE, runtime.callbacks().callback(
                    "opponents_page", Integer.toString(currentPage - 1))));
        }
        if (currentPage < totalPages) {
            navigation.add(new Button(NEXT_PAGE, runtime.callbacks().callback(
                    "opponents_page", Integer.toString(currentPage + 1))));
        }
        if (!navigation.isEmpty()) {
            rows.add(navigation);
        }
        rows.add(List.of(new Button(BACK_TO_MENU, runtime.callbacks().callback("back"))));

        return List.of(new Outgoing(runtime.chatId(), new Message(text.toString(), rows)));
    }

    /**
     * Показывает доступные уровни ботов.
     *
     * @param runtime контекст выполнения
     * @return сообщение со списком уровней
     */
    public List<Outgoing> botLevels(CommandRuntime runtime) {
        StringBuilder text = new StringBuilder("🤖 Выбери уровень бота:");
        List<List<Button>> rows = new ArrayList<>();
        PlayerBattleState state = battleService.getState(runtime.userId());
        int remaining = dailyBotRewardLimit == 0
                ? 0
                : Math.max(0, dailyBotRewardLimit - state.botWinsToday());

        for (int index = 0; index < botLevels.size(); index++) {
            BotLevelConfig level = botLevels.get(index);
            int number = index + 1;
            String difficulty = difficulty(index);
            text.append("\n").append(number).append(". ").append(difficulty)
                    .append(" — ").append(level.name())
                    .append(" — +").append(level.winGems()).append(' ').append(currencyEmoji)
                    .append(", осталось наград: ").append(remaining);
            rows.add(List.of(new Button(
                    difficulty + " · +" + level.winGems() + " " + currencyEmoji
                            + " · осталось " + remaining,
                    runtime.callbacks().callback("bot", Integer.toString(number)))));
        }
        rows.add(List.of(new Button(BACK_TO_MENU, runtime.callbacks().callback("back"))));

        return List.of(new Outgoing(runtime.chatId(), new Message(text.toString(), rows)));
    }

    private String difficulty(int index) {
        return switch (index) {
            case 0 -> "Лёгкий";
            case 1 -> "Средний";
            case 2 -> "Сложный";
            default -> "Уровень " + (index + 1);
        };
    }

    /**
     * Показывает условия боя с выбранным ботом.
     *
     * @param preview условия боя
     * @param runtime контекст выполнения
     * @return сообщение с подтверждением
     */
    public List<Outgoing> botPreview(BotBattlePreview preview, CommandRuntime runtime) {
        BotLevelConfig level = preview.level();
        String rarity = level.minRarity() == level.maxRarity()
                ? heroRenderer.title(level.minRarity())
                : heroRenderer.title(level.minRarity())
                        + "–" + heroRenderer.title(level.maxRarity());

        StringBuilder text = new StringBuilder("🤖 ")
                .append(level.name())
                .append("\nРедкость: ").append(rarity)
                .append("\nНаграда за победу: +").append(preview.winGems())
                .append(' ').append(currencyEmoji)
                .append("\nНаграждённых побед сегодня: ")
                .append(preview.dailyWinsUsed())
                .append('/')
                .append(preview.dailyWinsLimit());

        if (!preview.rewardAvailable()) {
            text.append("\n\n⚠️ Суточный лимит исчерпан: победа будет без валюты.");
        }
        text.append("\n\nНачать бой?");

        List<List<Button>> rows = List.of(
                List.of(new Button("⚔️ В бой",
                        runtime.callbacks().callback("confirm_bot"))),
                List.of(new Button(BACK_TO_MENU, runtime.callbacks().callback("back")))
        );
        return List.of(new Outgoing(runtime.chatId(), new Message(text.toString(), rows)));
    }

    /**
     * Формирует отчёт о бое.
     *
     * @param report  отчёт
     * @param runtime контекст выполнения
     * @return сообщение с отчётом
     */
    public List<Outgoing> report(BattleReport report, CommandRuntime runtime) {
        return List.of(new Outgoing(runtime.chatId(), renderer.renderReport(report)));
    }

    /**
     * Формирует сообщение об ошибке.
     *
     * @param runtime контекст выполнения
     * @param text    текст ошибки
     * @return сообщение
     */
    public Outgoing error(CommandRuntime runtime, String text) {
        return new Outgoing(runtime.chatId(), new Message(text));
    }
}
