package com.avengers.cardgame.fakes;

import com.avengers.cardgame.bot.Bot;
import com.avengers.cardgame.service.CommandContext;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * Фабрика контекста команды для тестов.
 * <p>
 * Позволяет задавать аргументы одной строкой и разбивает их по пробелам.
 */
public final class TestCommandContext {

    private TestCommandContext() {
    }

    /**
     * Создаёт контекст команды.
     *
     * @param userId        идентификатор пользователя
     * @param chatId        идентификатор чата
     * @param userName      имя пользователя, может быть {@code null}
     * @param rawArguments  аргументы команды одной строкой
     * @param bot           бот для отправки ответов
     * @return контекст команды
     */
    public static CommandContext of(long userId, long chatId, @Nullable String userName,
                                    String rawArguments, Bot bot) {
        List<String> arguments = rawArguments == null || rawArguments.isBlank()
                ? List.of()
                : List.of(rawArguments.trim().split("\\s+"));
        return new CommandContext(userId, chatId, userName, arguments, bot);
    }
}
