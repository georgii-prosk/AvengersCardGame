package com.avengers.cardgame.command;

/**
 * Контекст выполнения перехода команды: данные запроса и callback-фабрика сессии.
 *
 * @param context   контекст пользователя и чата
 * @param callbacks фабрика callback-ов текущей сессии
 */
public record CommandRuntime(
        CommandContext context,
        FlowCallbacks callbacks
) {

    public long userId() {
        return context.userId();
    }

    public long chatId() {
        return context.chatId();
    }
}
