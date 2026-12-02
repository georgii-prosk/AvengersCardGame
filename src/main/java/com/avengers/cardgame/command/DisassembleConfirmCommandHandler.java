package com.avengers.cardgame.command;

import com.avengers.cardgame.exception.AppException;
import com.avengers.cardgame.exception.NotEnoughCardsException;
import com.avengers.cardgame.model.Hero;
import com.avengers.cardgame.presentation.DisassembleRenderer;
import com.avengers.cardgame.repository.HeroRepository;
import com.avengers.cardgame.service.CardService;
import com.avengers.cardgame.service.CommandContext;
import com.avengers.cardgame.service.CommandHandler;
import com.avengers.cardgame.service.DisassembleResult;

import java.util.List;

/**
 * Обработчик команды /disassemble_confirm (выполнение разбора карточек).
 */
public class DisassembleConfirmCommandHandler implements CommandHandler {

    /** Сервис карточек. */
    private final CardService cardService;

    /** Репозиторий героев. */
    private final HeroRepository heroRepository;

    /** Эмодзи игровых кусочков. */
    private final String shardsEmoji;

    /** Рендерер разбора карточек. */
    private final DisassembleRenderer disassembleRenderer = new DisassembleRenderer();

    /**
     * @param cardService    сервис карточек
     * @param heroRepository репозиторий героев
     * @param shardsEmoji    эмодзи игровых кусочков
     */
    public DisassembleConfirmCommandHandler(CardService cardService, HeroRepository heroRepository,
                                            String shardsEmoji) {
        this.cardService = cardService;
        this.heroRepository = heroRepository;
        this.shardsEmoji = shardsEmoji;
    }

    @Override
    public void handle(CommandContext context) throws AppException {
        List<String> arguments = context.arguments();
        if (arguments.size() != 2) {
            context.bot().sendMessage(disassembleRenderer.renderInvalidQuantity(), context.chatId());
            return;
        }
        long heroId;
        int quantity;
        try {
            heroId = Long.parseLong(arguments.get(0));
            quantity = Integer.parseInt(arguments.get(1));
        } catch (NumberFormatException exception) {
            context.bot().sendMessage(disassembleRenderer.renderInvalidQuantity(), context.chatId());
            return;
        }

        try {
            DisassembleResult result = cardService.disassemble(context.userId(), heroId, quantity);
            context.bot().sendMessage(
                    disassembleRenderer.renderResult(result, shardsEmoji), context.chatId());
        } catch (NotEnoughCardsException exception) {
            String heroName = heroRepository.findById(exception.heroId())
                    .map(Hero::name)
                    .orElse("этой карточки");
            context.bot().sendMessage(
                    disassembleRenderer.renderNotEnoughCards(heroName, exception.available()), context.chatId());
        }
    }
}
