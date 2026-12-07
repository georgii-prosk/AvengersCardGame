package com.avengers.cardgame.command;

import com.avengers.cardgame.command.commands.cancel.CancelCommand;
import com.avengers.cardgame.command.commands.craft.CraftCommand;
import com.avengers.cardgame.command.commands.daily.DailyCommand;
import com.avengers.cardgame.command.commands.disassemble.DisassembleCommand;
import com.avengers.cardgame.command.commands.help.HelpCommand;
import com.avengers.cardgame.command.commands.inventory.InventoryCommand;
import com.avengers.cardgame.command.commands.market.MarketCommand;
import com.avengers.cardgame.command.commands.profile.ProfileCommand;
import com.avengers.cardgame.command.commands.sell.SellCommand;
import com.avengers.cardgame.command.commands.setbio.SetBioCommand;
import com.avengers.cardgame.command.commands.setname.SetNameCommand;
import com.avengers.cardgame.command.commands.start.StartCommand;
import com.avengers.cardgame.config.GameConfig;
import com.avengers.cardgame.presentation.InventoryLoader;
import com.avengers.cardgame.repository.HeroRepository;
import com.avengers.cardgame.repository.UserCardRepository;
import com.avengers.cardgame.service.CardService;
import com.avengers.cardgame.service.MarketService;
import com.avengers.cardgame.service.UserService;

import java.time.Clock;
import java.util.List;

/**
 * Создаёт реестр команд бота.
 */
public final class CommandRegistration {

    private final UserService userService;
    private final CardService cardService;
    private final MarketService marketService;
    private final UserCardRepository userCardRepository;
    private final HeroRepository heroRepository;
    private final GameConfig gameConfig;
    private final TokenGenerator tokenGenerator;
    private final CallbackCodec callbackCodec;
    private final Clock clock;
    private final CommandMessages messages;
    private List<Command> commands = List.of();

    public CommandRegistration(
            UserService userService,
            CardService cardService,
            MarketService marketService,
            UserCardRepository userCardRepository,
            HeroRepository heroRepository,
            GameConfig gameConfig,
            TokenGenerator tokenGenerator,
            CallbackCodec callbackCodec,
            Clock clock,
            CommandMessages messages
    ) {
        this.userService = userService;
        this.cardService = cardService;
        this.marketService = marketService;
        this.userCardRepository = userCardRepository;
        this.heroRepository = heroRepository;
        this.gameConfig = gameConfig;
        this.tokenGenerator = tokenGenerator;
        this.callbackCodec = callbackCodec;
        this.clock = clock;
        this.messages = messages;
    }

    public CommandRegistry registry() {
        InventoryLoader inventoryLoader =
                new InventoryLoader(userCardRepository, heroRepository);

        List<Command> raw = List.of(
                new StartCommand(),
                new HelpCommand(this::currentCommands),
                new ProfileCommand(userService),
                new SetNameCommand(userService, tokenGenerator, callbackCodec, clock, messages),
                new SetBioCommand(userService, tokenGenerator, callbackCodec, clock, messages),
                new DailyCommand(cardService),
                new InventoryCommand(inventoryLoader, tokenGenerator, callbackCodec, clock, messages),
                new DisassembleCommand(cardService, inventoryLoader, gameConfig.shardsEmoji(),
                        gameConfig.rarityConfigs(), tokenGenerator, callbackCodec, clock, messages),
                new CraftCommand(userService, cardService, gameConfig.rarityConfigs(),
                        gameConfig.shardsEmoji(), tokenGenerator, callbackCodec, clock, messages),
                new SellCommand(marketService, heroRepository, inventoryLoader,
                        gameConfig.rarityConfigs(), gameConfig.currencyEmoji(),
                        gameConfig.marketCommission().percent(),
                        tokenGenerator, callbackCodec, clock, messages),
                new MarketCommand(marketService, heroRepository, userService,
                        gameConfig.currencyEmoji(), gameConfig.marketCommission().percent(),
                        tokenGenerator, callbackCodec, clock, messages),
                new CancelCommand()
        );

        commands = raw.stream()
                .map(command -> new RegisteringCommand(command, userService))
                .map(Command.class::cast)
                .toList();

        return new CommandRegistry(commands);
    }

    private List<Command> currentCommands() {
        return commands;
    }
}
