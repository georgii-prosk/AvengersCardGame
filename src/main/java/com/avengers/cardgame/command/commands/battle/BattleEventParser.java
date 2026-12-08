package com.avengers.cardgame.command.commands.battle;

import com.avengers.cardgame.command.CallbackData;
import com.avengers.cardgame.command.EventParser;
import com.avengers.cardgame.command.UserInput;

import java.util.List;
import java.util.Optional;

/**
 * Разбирает ввод пользователя в события сценария боёв.
 */
public final class BattleEventParser implements EventParser<BattleState, BattleEvent, BattleData> {

    @Override
    public Optional<BattleEvent> parse(BattleState state, BattleData data, UserInput input) {
        if (input.source() == UserInput.Source.CALLBACK) {
            CallbackData callback = input.callback().orElseThrow();
            return switch (callback.action()) {
                case "random" -> Optional.of(new BattleEvent.RandomBattle());
                case "opponents" -> Optional.of(new BattleEvent.Opponents());
                case "opponents_page" -> firstInt(callback.args())
                        .filter(page -> page > 0)
                        .map(BattleEvent.OpponentsPage::new);
                case "opponent" -> firstLong(callback.args())
                        .map(BattleEvent.Opponent::new);
                case "bot_levels" -> Optional.of(new BattleEvent.BotLevels());
                case "bot" -> firstInt(callback.args())
                        .filter(level -> level > 0)
                        .map(BattleEvent.BotLevel::new);
                case "confirm_bot" -> Optional.of(new BattleEvent.ConfirmBot());
                case "back" -> Optional.of(new BattleEvent.Back());
                default -> Optional.empty();
            };
        }

        String raw = input.raw().trim();
        if (isBack(raw)) {
            return Optional.of(new BattleEvent.Back());
        }
        return switch (state) {
            case MENU -> menuEvent(raw);
            case OPPONENTS -> positiveInt(raw).map(BattleEvent.OpponentsPage::new);
            case BOT_LEVELS -> positiveInt(raw).map(BattleEvent.BotLevel::new);
            case CONFIRM_BOT -> isConfirm(raw)
                    ? Optional.of(new BattleEvent.ConfirmBot())
                    : Optional.empty();
        };
    }

    private Optional<BattleEvent> menuEvent(String raw) {
        if ("случайный".equalsIgnoreCase(raw) || "random".equalsIgnoreCase(raw)) {
            return Optional.of(new BattleEvent.RandomBattle());
        }
        if ("соперники".equalsIgnoreCase(raw) || "opponents".equalsIgnoreCase(raw)) {
            return Optional.of(new BattleEvent.Opponents());
        }
        if ("бот".equalsIgnoreCase(raw) || "боты".equalsIgnoreCase(raw)
                || "bot".equalsIgnoreCase(raw)) {
            return Optional.of(new BattleEvent.BotLevels());
        }
        return Optional.empty();
    }

    private boolean isBack(String raw) {
        return "назад".equalsIgnoreCase(raw) || "back".equalsIgnoreCase(raw);
    }

    private boolean isConfirm(String raw) {
        return "да".equalsIgnoreCase(raw)
                || "yes".equalsIgnoreCase(raw)
                || "в бой".equalsIgnoreCase(raw);
    }

    private Optional<Integer> positiveInt(String raw) {
        try {
            int value = Integer.parseInt(raw);
            return value > 0 ? Optional.of(value) : Optional.empty();
        } catch (NumberFormatException exception) {
            return Optional.empty();
        }
    }

    private Optional<Integer> firstInt(List<String> args) {
        if (args.isEmpty()) {
            return Optional.empty();
        }
        try {
            return Optional.of(Integer.parseInt(args.getFirst()));
        } catch (NumberFormatException exception) {
            return Optional.empty();
        }
    }

    private Optional<Long> firstLong(List<String> args) {
        if (args.isEmpty()) {
            return Optional.empty();
        }
        try {
            return Optional.of(Long.parseLong(args.getFirst()));
        } catch (NumberFormatException exception) {
            return Optional.empty();
        }
    }
}
