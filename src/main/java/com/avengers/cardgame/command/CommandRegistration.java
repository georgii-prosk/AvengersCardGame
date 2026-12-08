package com.avengers.cardgame.command;

import com.avengers.cardgame.command.commands.battle.BattleCommand;
import com.avengers.cardgame.command.commands.cancel.CancelCommand;
import com.avengers.cardgame.command.commands.craft.CraftCommand;
import com.avengers.cardgame.command.commands.daily.DailyCommand;
import com.avengers.cardgame.command.commands.deck.DeckCommand;
import com.avengers.cardgame.command.commands.disassemble.DisassembleCommand;
import com.avengers.cardgame.command.commands.help.HelpCommand;
import com.avengers.cardgame.command.commands.inventory.InventoryCommand;
import com.avengers.cardgame.command.commands.market.MarketCommand;
import com.avengers.cardgame.command.commands.profile.ProfileCommand;
import com.avengers.cardgame.command.commands.promo.PromoCommand;
import com.avengers.cardgame.command.commands.promo.admin.PromoAdminCommand;
import com.avengers.cardgame.command.commands.promo.admin.PromoCreateCommand;
import com.avengers.cardgame.command.commands.sell.SellCommand;
import com.avengers.cardgame.command.commands.setbio.SetBioCommand;
import com.avengers.cardgame.command.commands.setname.SetNameCommand;
import com.avengers.cardgame.command.commands.start.StartCommand;
import com.avengers.cardgame.command.commands.top.TopCommand;
import com.avengers.cardgame.config.GameConfig;
import com.avengers.cardgame.presentation.BattleRenderer;
import com.avengers.cardgame.presentation.InventoryLoader;
import com.avengers.cardgame.repository.HeroRepository;
import com.avengers.cardgame.repository.UserCardRepository;
import com.avengers.cardgame.service.AdminAccess;
import com.avengers.cardgame.service.BattleService;
import com.avengers.cardgame.service.CardService;
import com.avengers.cardgame.service.DeckService;
import com.avengers.cardgame.service.MarketService;
import com.avengers.cardgame.service.PromoDraftService;
import com.avengers.cardgame.service.PromoService;
import com.avengers.cardgame.service.UserService;

import java.util.List;

/**
 * Создаёт реестр команд бота.
 */
public final class CommandRegistration {

    private final UserService userService;
    private final CardService cardService;
    private final MarketService marketService;
    private final PromoService promoService;
    private final PromoDraftService promoDraftService;
    private final AdminAccess adminAccess;
    private final UserCardRepository userCardRepository;
    private final HeroRepository heroRepository;
    private final DeckService deckService;
    private final BattleService battleService;
    private final BattleRenderer battleRenderer;
    private final GameConfig gameConfig;
    private final TokenGenerator tokenGenerator;
    private final CallbackCodec callbackCodec;
    private final CommandMessages messages;
    private List<Command> commands = List.of();

    public CommandRegistration(
            UserService userService,
            CardService cardService,
            MarketService marketService,
            PromoService promoService,
            PromoDraftService promoDraftService,
            AdminAccess adminAccess,
            UserCardRepository userCardRepository,
            HeroRepository heroRepository,
            DeckService deckService,
            BattleService battleService,
            BattleRenderer battleRenderer,
            GameConfig gameConfig,
            TokenGenerator tokenGenerator,
            CallbackCodec callbackCodec,
            CommandMessages messages
    ) {
        this.userService = userService;
        this.cardService = cardService;
        this.marketService = marketService;
        this.promoService = promoService;
        this.promoDraftService = promoDraftService;
        this.adminAccess = adminAccess;
        this.userCardRepository = userCardRepository;
        this.heroRepository = heroRepository;
        this.deckService = deckService;
        this.battleService = battleService;
        this.battleRenderer = battleRenderer;
        this.gameConfig = gameConfig;
        this.tokenGenerator = tokenGenerator;
        this.callbackCodec = callbackCodec;
        this.messages = messages;
    }

    public CommandRegistry registry() {
        InventoryLoader inventoryLoader =
                new InventoryLoader(userCardRepository, heroRepository);

        List<Command> raw = List.of(
                new StartCommand(),
                new HelpCommand(this::currentCommands),
                new ProfileCommand(userService, battleService),
                new SetNameCommand(userService, tokenGenerator, callbackCodec, messages),
                new SetBioCommand(userService, tokenGenerator, callbackCodec, messages),
                new DailyCommand(cardService),
                new DeckCommand(deckService, heroRepository, tokenGenerator,
                        callbackCodec, messages),
                new BattleCommand(battleService, gameConfig.battle().botLevels(),
                        battleRenderer, gameConfig.currencyEmoji(),
                        gameConfig.battle().dailyBotRewardLimit(),
                        tokenGenerator, callbackCodec, messages),
                new TopCommand(battleService, battleRenderer, 10),
                new PromoCommand(promoService, tokenGenerator, callbackCodec, messages,
                        gameConfig.currencyEmoji(), gameConfig.shardsEmoji()),
                new PromoCreateCommand(promoDraftService, adminAccess, heroRepository,
                        tokenGenerator, callbackCodec, messages,
                        gameConfig.currencyEmoji(), gameConfig.shardsEmoji()),
                new PromoAdminCommand(promoService, adminAccess, tokenGenerator,
                        callbackCodec, messages),
                new InventoryCommand(inventoryLoader, tokenGenerator, callbackCodec, messages),
                new DisassembleCommand(cardService, inventoryLoader, gameConfig.shardsEmoji(),
                        gameConfig.rarityConfigs(), tokenGenerator, callbackCodec, messages),
                new CraftCommand(userService, cardService, gameConfig.rarityConfigs(),
                        gameConfig.shardsEmoji(), tokenGenerator, callbackCodec, messages),
                new SellCommand(marketService, heroRepository, inventoryLoader,
                        gameConfig.rarityConfigs(), gameConfig.currencyEmoji(),
                        gameConfig.marketCommission().percent(),
                        tokenGenerator, callbackCodec, messages),
                new MarketCommand(marketService, heroRepository, userService,
                        gameConfig.currencyEmoji(), gameConfig.marketCommission().percent(),
                        tokenGenerator, callbackCodec, messages),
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
