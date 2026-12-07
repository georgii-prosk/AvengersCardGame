package com.avengers.cardgame.command.commands.sell;

import com.avengers.cardgame.command.CallbackCodec;
import com.avengers.cardgame.command.CallbackData;
import com.avengers.cardgame.command.CommandContext;
import com.avengers.cardgame.command.CommandMessages;
import com.avengers.cardgame.command.CommandOutcome;
import com.avengers.cardgame.command.CommandStart;
import com.avengers.cardgame.command.TokenGenerator;
import com.avengers.cardgame.command.UserInput;
import com.avengers.cardgame.config.GameConfig;
import com.avengers.cardgame.config.TestGameConfig;
import com.avengers.cardgame.fakes.FakeMarketService;
import com.avengers.cardgame.fakes.InMemoryHeroRepository;
import com.avengers.cardgame.fakes.InMemoryUserCardRepository;
import com.avengers.cardgame.fakes.InMemoryUserRepository;
import com.avengers.cardgame.model.Hero;
import com.avengers.cardgame.model.HeroRarity;
import com.avengers.cardgame.model.MarketListing;
import com.avengers.cardgame.model.PlayerName;
import com.avengers.cardgame.model.User;
import com.avengers.cardgame.presentation.InventoryLoader;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Интеграционный тест сценария /sell.
 */
class SellCommandTest {

    private static final long USER_ID = 1L;
    private static final long CHAT_ID = 10L;
    private static final long HERO_ID = 5L;

    private final Clock clock = Clock.fixed(
            Instant.parse("2026-01-01T00:00:00Z"), ZoneOffset.UTC);
    private final TokenGenerator tokens = () -> "token123";
    private final CallbackCodec codec = new CallbackCodec();
    private final CommandMessages messages = new CommandMessages();
    private final GameConfig gameConfig = new TestGameConfig().defaultConfig();

    @Test
    @DisplayName("Выбор карточки, цены и подтверждение создают лот")
    void createsListingThroughCallbacks() throws Exception {
        InMemoryUserRepository users = new InMemoryUserRepository();
        users.save(new User(USER_ID, PlayerName.of("Seller")));

        Hero hero = new Hero(HERO_ID, "Pepper", HeroRarity.COMMON, 5, 15, 20, "c");
        InMemoryHeroRepository heroes = new InMemoryHeroRepository();
        heroes.save(hero);

        InMemoryUserCardRepository cards = new InMemoryUserCardRepository(users);
        cards.addCard(USER_ID, HERO_ID);

        FakeMarketService market = new FakeMarketService();
        market.createReturns(new MarketListing(1L, USER_ID, HERO_ID, 100, LocalDateTime.now()));

        SellCommand command = new SellCommand(
                market, heroes, new InventoryLoader(cards, heroes),
                gameConfig.rarityConfigs(), gameConfig.currencyEmoji(),
                gameConfig.marketCommission().percent(), tokens, codec, clock, messages);

        CommandStart start = command.start(context(), List.of());
        CommandContext ctx = context();
        CommandOutcome afterPick = start.activeCommand().orElseThrow().handle(
                ctx, callback(start, "pick", Long.toString(HERO_ID)));
        assertTrue(afterPick.next().isPresent());

        CommandOutcome afterPrice = afterPick.next().orElseThrow().handle(
                ctx, callback(start, "price", Long.toString(HERO_ID), "100"));
        CommandOutcome afterConfirm = afterPrice.next().orElseThrow().handle(
                ctx, callback(start, "confirm", Long.toString(HERO_ID), "100"));

        assertTrue(afterConfirm.next().isEmpty());
        assertEquals("✅ Лот #1 создан: ⚪ Pepper [Обычная] за 100 💎.",
                afterConfirm.effects().getFirst().message().text());
    }

    private CommandContext context() {
        return new CommandContext(USER_ID, CHAT_ID, "Seller");
    }

    private UserInput callback(CommandStart start, String action, String... args) {
        String token = start.activeCommand().orElseThrow().token();
        String raw = codec.encode(token, action, args);
        CallbackData data = codec.decode(raw).orElseThrow();
        return new UserInput(UserInput.Source.CALLBACK, raw, java.util.Optional.of(data));
    }
}
