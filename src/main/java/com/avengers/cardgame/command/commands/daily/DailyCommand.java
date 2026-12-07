package com.avengers.cardgame.command.commands.daily;

import com.avengers.cardgame.command.Command;
import com.avengers.cardgame.command.CommandContext;
import com.avengers.cardgame.command.CommandName;
import com.avengers.cardgame.command.CommandStart;
import com.avengers.cardgame.exception.AppException;
import com.avengers.cardgame.messaging.Message;
import com.avengers.cardgame.messaging.Outgoing;
import com.avengers.cardgame.model.Hero;
import com.avengers.cardgame.presentation.HeroRenderer;
import com.avengers.cardgame.service.CardService;
import com.avengers.cardgame.service.Cooldown;
import com.avengers.cardgame.service.DailyRewardResult;
import com.avengers.cardgame.service.Success;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Команда /daily.
 */
public final class DailyCommand implements Command {

    private final CommandName name = new CommandName("/daily");
    private final CardService cardService;
    private final HeroRenderer heroRenderer = new HeroRenderer();

    public DailyCommand(CardService cardService) {
        this.cardService = cardService;
    }

    @Override
    public CommandName name() {
        return name;
    }

    @Override
    public String description() {
        return "получить ежедневные карточки.";
    }

    @Override
    public CommandStart start(CommandContext ctx, List<String> args) throws AppException {
        String cooldownTemplate = "Ежедневная награда пока недоступна. Загляни через %s.";
        String congratsTemplate = "🎁 Ежедневная награда! Тебе выпало карточек: %d";
        DailyRewardResult result = cardService.grantDaily(ctx.userId());
        List<Outgoing> effects = new ArrayList<>();

        if (result instanceof Cooldown(Duration timeUntilNextClaim)) {
            effects.add(new Outgoing(ctx.chatId(), new Message(
                    cooldownTemplate.formatted(formatTimeLeft(timeUntilNextClaim)))));
        } else if (result instanceof Success(List<Hero> heroes)) {
            effects.add(new Outgoing(ctx.chatId(), new Message(
                    congratsTemplate.formatted(heroes.size()))));
            for (Hero hero : heroes) {
                effects.add(new Outgoing(ctx.chatId(), new Message(heroRenderer.render(hero))));
            }
        }

        return new CommandStart(Optional.empty(), effects);
    }

    private String formatTimeLeft(Duration timeLeft) {
        long minutesInHour = 60;
        long minutes = Math.max(1, timeLeft.plusMinutes(1).minusNanos(1).toMinutes());
        long hours = minutes / minutesInHour;
        long remainingMinutes = minutes % minutesInHour;

        if (hours == 0) {
            return remainingMinutes + " мин";
        }
        if (remainingMinutes == 0) {
            return hours + " ч";
        }
        return hours + " ч " + remainingMinutes + " мин";
    }
}
