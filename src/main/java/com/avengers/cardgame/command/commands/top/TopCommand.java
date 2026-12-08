package com.avengers.cardgame.command.commands.top;

import com.avengers.cardgame.command.Command;
import com.avengers.cardgame.command.CommandContext;
import com.avengers.cardgame.command.CommandName;
import com.avengers.cardgame.command.CommandStart;
import com.avengers.cardgame.exception.UserNotFoundException;
import com.avengers.cardgame.messaging.Message;
import com.avengers.cardgame.messaging.Outgoing;
import com.avengers.cardgame.model.TopPlayer;
import com.avengers.cardgame.presentation.BattleRenderer;
import com.avengers.cardgame.service.BattleService;

import java.util.List;
import java.util.Optional;

/**
 * Команда /top: рейтинг игроков и место пользователя.
 */
public final class TopCommand implements Command {

    private static final String USER_NOT_FOUND =
            "Пользователь не найден. Начните с /start.";

    private final CommandName name = new CommandName("/top");
    private final BattleService battleService;
    private final BattleRenderer renderer;
    private final int limit;

    /**
     * @param battleService сервис боёв
     * @param renderer      рендерер рейтинга
     * @param limit         количество мест в топе
     */
    public TopCommand(BattleService battleService, BattleRenderer renderer, int limit) {
        if (limit <= 0) {
            throw new IllegalArgumentException("Top limit must be positive");
        }
        this.battleService = battleService;
        this.renderer = renderer;
        this.limit = limit;
    }

    @Override
    public CommandName name() {
        return name;
    }

    @Override
    public String description() {
        return "показать рейтинг игроков.";
    }

    @Override
    public CommandStart start(CommandContext ctx, List<String> args) {
        try {
            List<TopPlayer> top = battleService.getTop(limit);
            TopPlayer place = battleService.getPlayerPlace(ctx.userId());
            return new CommandStart(Optional.empty(), List.of(
                    new Outgoing(ctx.chatId(), renderer.renderTop(top, place))));
        } catch (UserNotFoundException exception) {
            return new CommandStart(Optional.empty(), List.of(
                    new Outgoing(ctx.chatId(), new Message(USER_NOT_FOUND))));
        }
    }
}
