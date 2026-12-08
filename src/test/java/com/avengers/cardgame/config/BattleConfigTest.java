package com.avengers.cardgame.config;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Тесты для {@link BattleConfig}.
 */
class BattleConfigTest {

    @Test
    @DisplayName("Находит настроенный уровень бота по номеру")
    void findsBotLevel() {
        BattleConfig config = BattleConfig.defaults();

        Assertions.assertTrue(config.findBotLevel(1).isPresent());
        Assertions.assertEquals("Рядовой Гидры", config.findBotLevel(1).orElseThrow().name());
        Assertions.assertTrue(config.findBotLevel(0).isEmpty());
        Assertions.assertTrue(config.findBotLevel(config.botLevels().size() + 1).isEmpty());
    }
}
