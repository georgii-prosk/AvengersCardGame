package com.avengers.cardgame.command.commands.battle;

import com.avengers.cardgame.command.CommandRuntime;
import com.avengers.cardgame.config.BotLevelConfig;
import com.avengers.cardgame.dfa.StateMachine;
import com.avengers.cardgame.dfa.StateMachineBuilder;
import com.avengers.cardgame.dfa.TransitionResult;
import com.avengers.cardgame.exception.BattleCooldownException;
import com.avengers.cardgame.exception.BattleInProgressException;
import com.avengers.cardgame.exception.DeckIncompleteException;
import com.avengers.cardgame.exception.OpponentUnavailableException;
import com.avengers.cardgame.exception.UserNotFoundException;
import com.avengers.cardgame.messaging.Outgoing;
import com.avengers.cardgame.dto.BattleReport;
import com.avengers.cardgame.service.BattleService;
import com.avengers.cardgame.service.BotBattlePreview;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Таблица переходов сценария боёв.
 */
public final class BattleTransitions {

    private static final String DECK_INCOMPLETE =
            "Для боя нужна полная колода. Настрой её через /deck.";
    private static final String NO_OPPONENTS = "Сейчас нет доступных соперников.";
    private static final String BATTLE_IN_PROGRESS =
            "Бой уже обрабатывается. Попробуй чуть позже.";
    private static final String USER_NOT_FOUND =
            "Пользователь не найден. Начните с /start.";
    private static final String UNKNOWN_BOT = "Неизвестный уровень бота.";

    private final BattleService battleService;
    private final List<BotLevelConfig> botLevels;
    private final BattlePresenter presenter;

    /**
     * @param battleService сервис боёв
     * @param botLevels     настроенные уровни ботов
     * @param presenter     презентер сценария
     */
    public BattleTransitions(
            BattleService battleService,
            List<BotLevelConfig> botLevels,
            BattlePresenter presenter
    ) {
        this.battleService = battleService;
        this.botLevels = List.copyOf(botLevels);
        this.presenter = presenter;
    }

    /**
     * Собирает автомат сценария.
     *
     * @return автомат
     */
    public StateMachine<BattleState, BattleEvent, BattleData,
            CommandRuntime, Outgoing> build() {
        return new StateMachineBuilder<BattleState, BattleEvent, BattleData,
                CommandRuntime, Outgoing>()
                .from(BattleState.MENU)
                    .on(BattleEvent.RandomBattle.class, (state, data, event, runtime) ->
                            runRandom(runtime))
                    .on(BattleEvent.Opponents.class, (state, data, event, runtime) ->
                            openOpponents(runtime))
                    .on(BattleEvent.BotLevels.class, (state, data, event, runtime) ->
                            openBotLevels(runtime))
                    .on(BattleEvent.Back.class, (state, data, event, runtime) ->
                            menu(runtime))
                .from(BattleState.OPPONENTS)
                    .on(BattleEvent.OpponentsPage.class, (state, data, event, runtime) ->
                            page(data, event.page(), runtime))
                    .on(BattleEvent.Opponent.class, (state, data, event, runtime) ->
                            runPvp(event.userId(), runtime))
                    .on(BattleEvent.Back.class, (state, data, event, runtime) ->
                            menu(runtime))
                .from(BattleState.BOT_LEVELS)
                    .on(BattleEvent.BotLevel.class, (state, data, event, runtime) ->
                            openBotPreview(event.level(), runtime))
                    .on(BattleEvent.Back.class, (state, data, event, runtime) ->
                            menu(runtime))
                .from(BattleState.CONFIRM_BOT)
                    .on(BattleEvent.ConfirmBot.class, (state, data, event, runtime) ->
                            runBot(data, runtime))
                    .on(BattleEvent.Back.class, (state, data, event, runtime) ->
                            openBotLevels(runtime))
                .build();
    }

    private TransitionResult<BattleState, BattleData, Outgoing> menu(CommandRuntime runtime) {
        BattleData data = BattleData.initial();
        return new TransitionResult<>(
                Optional.of(BattleState.MENU), data,
                presenter.menu(runtime.userId(), runtime));
    }

    private TransitionResult<BattleState, BattleData, Outgoing> openOpponents(
            CommandRuntime runtime
    ) {
        BattleData data = BattleData.initial();
        return new TransitionResult<>(
                Optional.of(BattleState.OPPONENTS), data,
                presenter.opponents(runtime.userId(), data.opponentsPage(), runtime));
    }

    private TransitionResult<BattleState, BattleData, Outgoing> page(
            BattleData data, int page, CommandRuntime runtime
    ) {
        if (page <= 0) {
            return fail(BattleState.OPPONENTS, data, runtime,
                    "Некорректный номер страницы.");
        }
        BattleData updated = data.withPage(page);
        return new TransitionResult<>(
                Optional.of(BattleState.OPPONENTS), updated,
                presenter.opponents(runtime.userId(), page, runtime));
    }

    private TransitionResult<BattleState, BattleData, Outgoing> openBotLevels(
            CommandRuntime runtime
    ) {
        BattleData data = BattleData.initial();
        return new TransitionResult<>(
                Optional.of(BattleState.BOT_LEVELS), data,
                presenter.botLevels(runtime));
    }

    private TransitionResult<BattleState, BattleData, Outgoing> openBotPreview(
            int levelNumber, CommandRuntime runtime
    ) {
        if (levelNumber < 1 || levelNumber > botLevels.size()) {
            return fail(BattleState.MENU, BattleData.initial(), runtime, UNKNOWN_BOT);
        }
        BotLevelConfig level = botLevels.get(levelNumber - 1);
        try {
            BotBattlePreview preview = battleService.previewBot(runtime.userId(), level);
            BattleData data = BattleData.initial().withBotPreview(preview);
            return new TransitionResult<>(
                    Optional.of(BattleState.CONFIRM_BOT), data,
                    presenter.botPreview(preview, runtime));
        } catch (DeckIncompleteException exception) {
            return fail(BattleState.MENU, BattleData.initial(), runtime, DECK_INCOMPLETE);
        }
    }

    private TransitionResult<BattleState, BattleData, Outgoing> runRandom(
            CommandRuntime runtime
    ) {
        try {
            BattleReport report = battleService.battleRandom(runtime.userId());
            return afterBattle(report, runtime);
        } catch (DeckIncompleteException exception) {
            return fail(BattleState.MENU, BattleData.initial(), runtime, DECK_INCOMPLETE);
        } catch (OpponentUnavailableException exception) {
            return fail(BattleState.MENU, BattleData.initial(), runtime, NO_OPPONENTS);
        } catch (BattleInProgressException exception) {
            return fail(BattleState.MENU, BattleData.initial(), runtime, BATTLE_IN_PROGRESS);
        } catch (BattleCooldownException exception) {
            return fail(BattleState.MENU, BattleData.initial(), runtime,
                    cooldownText(exception));
        } catch (UserNotFoundException exception) {
            return fail(BattleState.MENU, BattleData.initial(), runtime, USER_NOT_FOUND);
        }
    }

    private TransitionResult<BattleState, BattleData, Outgoing> runPvp(
            long opponentId, CommandRuntime runtime
    ) {
        try {
            BattleReport report = battleService.battle(runtime.userId(), opponentId);
            return afterBattle(report, runtime);
        } catch (DeckIncompleteException exception) {
            return fail(BattleState.MENU, BattleData.initial(), runtime, DECK_INCOMPLETE);
        } catch (OpponentUnavailableException exception) {
            return fail(BattleState.MENU, BattleData.initial(), runtime, NO_OPPONENTS);
        } catch (BattleInProgressException exception) {
            return fail(BattleState.MENU, BattleData.initial(), runtime, BATTLE_IN_PROGRESS);
        } catch (BattleCooldownException exception) {
            return fail(BattleState.MENU, BattleData.initial(), runtime,
                    cooldownText(exception));
        } catch (UserNotFoundException exception) {
            return fail(BattleState.MENU, BattleData.initial(), runtime, USER_NOT_FOUND);
        }
    }

    private TransitionResult<BattleState, BattleData, Outgoing> runBot(
            BattleData data, CommandRuntime runtime
    ) {
        BotBattlePreview preview = data.botPreview();
        if (preview == null) {
            return fail(BattleState.MENU, BattleData.initial(), runtime, UNKNOWN_BOT);
        }
        try {
            BotBattlePreview current = battleService.previewBot(
                    runtime.userId(), preview.level());
            if (!current.equals(preview)) {
                BattleData updated = data.withBotPreview(current);
                return new TransitionResult<>(
                        Optional.of(BattleState.CONFIRM_BOT), updated,
                        presenter.botPreview(current, runtime));
            }
            BattleReport report = battleService.battleBot(
                    runtime.userId(), preview.level());
            return afterBattle(report, runtime);
        } catch (DeckIncompleteException exception) {
            return fail(BattleState.MENU, BattleData.initial(), runtime, DECK_INCOMPLETE);
        } catch (BattleInProgressException exception) {
            return fail(BattleState.MENU, BattleData.initial(), runtime, BATTLE_IN_PROGRESS);
        } catch (BattleCooldownException exception) {
            return fail(BattleState.MENU, BattleData.initial(), runtime,
                    cooldownText(exception));
        } catch (UserNotFoundException exception) {
            return fail(BattleState.MENU, BattleData.initial(), runtime, USER_NOT_FOUND);
        }
    }

    private TransitionResult<BattleState, BattleData, Outgoing> afterBattle(
            BattleReport report, CommandRuntime runtime
    ) {
        List<Outgoing> effects = new ArrayList<>();
        effects.addAll(presenter.report(report, runtime));
        effects.addAll(presenter.menu(runtime.userId(), runtime));
        return new TransitionResult<>(
                Optional.of(BattleState.MENU), BattleData.initial(), effects);
    }

    private String cooldownText(BattleCooldownException exception) {
        long seconds = Math.max(1, exception.remaining().toSeconds());
        return "⏳ Подожди немного перед следующим боем. Осталось: "
                + seconds + " сек.";
    }

    private TransitionResult<BattleState, BattleData, Outgoing> fail(
            BattleState state, BattleData data, CommandRuntime runtime, String text
    ) {
        List<Outgoing> effects = new ArrayList<>();
        effects.add(presenter.error(runtime, text));
        effects.addAll(switch (state) {
            case MENU -> presenter.menu(runtime.userId(), runtime);
            case OPPONENTS -> presenter.opponents(
                    runtime.userId(), data.opponentsPage(), runtime);
            case BOT_LEVELS -> presenter.botLevels(runtime);
            case CONFIRM_BOT -> data.botPreview() == null
                    ? presenter.menu(runtime.userId(), runtime)
                    : presenter.botPreview(data.botPreview(), runtime);
        });
        return new TransitionResult<>(Optional.of(state), data, effects);
    }
}
