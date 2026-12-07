package com.avengers.cardgame.command;

import com.avengers.cardgame.config.GameConfig;
import com.avengers.cardgame.config.TestGameConfig;
import com.avengers.cardgame.fakes.FakeCardService;
import com.avengers.cardgame.fakes.FakeMarketService;
import com.avengers.cardgame.fakes.InMemoryHeroRepository;
import com.avengers.cardgame.fakes.InMemoryUserCardRepository;
import com.avengers.cardgame.fakes.InMemoryUserRepository;
import com.avengers.cardgame.model.Hero;
import com.avengers.cardgame.model.HeroRarity;
import com.avengers.cardgame.service.UserService;
import com.avengers.cardgame.service.impl.UserServiceImpl;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.security.SecureRandom;
import java.time.Clock;
import java.util.List;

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
        heroes.save(new Hero(1L, "Pepper", HeroRarity.COMMON, 5, 15, 20, "c"));
        GameConfig gameConfig = new TestGameConfig().defaultConfig();

        CommandRegistration registration = new CommandRegistration(
                userService,
                new FakeCardService(List.of(new Hero(1L, "Pepper", HeroRarity.COMMON, 5, 15, 20, "c"))),
                new FakeMarketService(),
                cards,
                heroes,
                gameConfig,
                new RandomTokenGenerator(new SecureRandom()),
                new CallbackCodec(),
                Clock.systemUTC(),
                new CommandMessages()
        );

        CommandRegistry registry = registration.registry();

        for (String name : List.of("/start", "/help", "/profile", "/setname", "/setbio",
                "/daily", "/inventory", "/disassemble", "/craft", "/sell", "/market", "/cancel")) {
            assertTrue(registry.find(name).isPresent(), "Не зарегистрирована команда " + name);
        }
    }
}
