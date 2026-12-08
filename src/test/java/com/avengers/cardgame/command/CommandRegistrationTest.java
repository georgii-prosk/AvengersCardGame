package com.avengers.cardgame.command;

import com.avengers.cardgame.config.GameConfig;
import com.avengers.cardgame.config.TestGameConfig;
import com.avengers.cardgame.fakes.FakeBattleService;
import com.avengers.cardgame.fakes.FakeCardService;
import com.avengers.cardgame.fakes.FakeHeroService;
import com.avengers.cardgame.fakes.FakeMarketService;
import com.avengers.cardgame.fakes.InMemoryDeckRepository;
import com.avengers.cardgame.fakes.InMemoryHeroRepository;
import com.avengers.cardgame.fakes.InMemoryMarketRepository;
import com.avengers.cardgame.fakes.InMemoryPromoRepository;
import com.avengers.cardgame.fakes.InMemoryUserCardRepository;
import com.avengers.cardgame.fakes.InMemoryUserRepository;
import com.avengers.cardgame.model.Hero;
import com.avengers.cardgame.model.HeroRarity;
import com.avengers.cardgame.presentation.BattleRenderer;
import com.avengers.cardgame.service.AdminAccess;
import com.avengers.cardgame.service.BattleService;
import com.avengers.cardgame.service.DeckService;
import com.avengers.cardgame.service.PromoDraftService;
import com.avengers.cardgame.service.PromoService;
import com.avengers.cardgame.service.UserService;
import com.avengers.cardgame.service.impl.ConfigAdminAccess;
import com.avengers.cardgame.service.impl.DeckServiceImpl;
import com.avengers.cardgame.service.impl.PromoDraftServiceImpl;
import com.avengers.cardgame.service.impl.PromoServiceImpl;
import com.avengers.cardgame.service.impl.UserServiceImpl;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.security.SecureRandom;
import java.time.Clock;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Проверяет, что пакет команд регистрирует весь набор команд.
 */
class CommandRegistrationTest {

    @Test
    @DisplayName("Регистрирует команды, работающие через диалоговый слой")
    void registersCommands() {
        InMemoryUserRepository users = new InMemoryUserRepository();
        UserService userService = new UserServiceImpl(users);
        InMemoryUserCardRepository cards = new InMemoryUserCardRepository(users);
        InMemoryHeroRepository heroes = new InMemoryHeroRepository();
        Hero hero = new Hero(1L, "Pepper", HeroRarity.COMMON, 5, 15, 20, "c");
        heroes.save(hero);
        GameConfig gameConfig = new TestGameConfig().defaultConfig();
        PromoService promoService = new PromoServiceImpl(
                new InMemoryPromoRepository(users, cards),
                new FakeHeroService(List.of(hero)),
                Clock.systemUTC());
        PromoDraftService promoDraftService = new PromoDraftServiceImpl(
                promoService, gameConfig.promo());
        AdminAccess adminAccess = new ConfigAdminAccess(Set.of(1L));
        InMemoryMarketRepository market = new InMemoryMarketRepository(users, cards);
        DeckService deckService = new DeckServiceImpl(
                new InMemoryDeckRepository(users, cards, market), cards);
        BattleService battleService = new FakeBattleService(1L);

        CommandRegistration registration = new CommandRegistration(
                userService,
                new FakeCardService(List.of(hero)),
                new FakeMarketService(),
                promoService,
                promoDraftService,
                adminAccess,
                cards,
                heroes,
                deckService,
                battleService,
                new BattleRenderer(gameConfig.currencyEmoji()),
                gameConfig,
                new RandomTokenGenerator(new SecureRandom()),
                new CallbackCodec(),
                new CommandMessages()
        );

        CommandRegistry registry = registration.registry();

        for (String name : List.of("/start", "/help", "/profile", "/setname", "/setbio",
                "/daily", "/deck", "/battle", "/top", "/promo", "/promo_create",
                "/promo_admin", "/inventory", "/disassemble", "/craft", "/sell",
                "/market", "/cancel")) {
            assertTrue(registry.find(name).isPresent(), "Не зарегистрирована команда " + name);
        }
    }
}
