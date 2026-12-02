package com.avengers.cardgame.command;

import com.avengers.cardgame.messaging.Message;
import com.avengers.cardgame.service.CommandContext;
import com.avengers.cardgame.service.CommandHandler;
import com.avengers.cardgame.service.command.CommandNames;

import java.util.List;

/**
 * Обработчик команды /help.
 */
public class HelpCommandHandler implements CommandHandler {

    @Override
    public void handle(CommandContext context) {
        List<String> lines = List.of(
                "%s - запуск бота.".formatted(CommandNames.START),
                "%s - помощь.".formatted(CommandNames.HELP),
                "%s - информация о твоём профиле в боте.".formatted(CommandNames.PROFILE),
                "%s - получить ежедневные карточки.".formatted(CommandNames.DAILY),
                "%s - показать твою коллекцию карточек.".formatted(CommandNames.INVENTORY),
                "%s - разобрать карточки на кусочки.".formatted(CommandNames.DISASSEMBLE),
                "%s - скрафтить карточку выбранной редкости за кусочки.".formatted(CommandNames.CRAFT),
                "%s - выставить карточку на продажу.".formatted(CommandNames.SELL),
                "%s - открыть рынок лотов.".formatted(CommandNames.MARKET),
                "%s - отменить текущее действие.".formatted(CommandNames.CANCEL),
                ("%s <name> - позволяет сменить отображаемое для других пользователей имя. "
                        + "Максимум 128 символов латиницей.").formatted(CommandNames.SET_NAME),
                ("%s <bio> - позволяет обновить короткое описание профиля. "
                        + "Максимум 256 символов латиницей или кириллицей + эмодзи и знаков препинания, "
                        + "пробелов, цифр, спецсимволы (/|\\<>@#$%%^&*(){}[]`~;:'\"-_=+).")
                        .formatted(CommandNames.SET_BIO)
        );

        context.bot().sendMessage(new Message(String.join("\n", lines) + "\n"), context.chatId());
    }
}
