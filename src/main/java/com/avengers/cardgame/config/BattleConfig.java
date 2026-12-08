package com.avengers.cardgame.config;

import com.avengers.cardgame.model.HeroRarity;
import org.jetbrains.annotations.NotNull;

import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * Настройки боёв: награды, рейтинг, суточные лимиты и параметры расчёта.
 * <p>
 * Все значения задаются в конфигурации. Рейтинговые дельты могут быть
 * отрицательными, но награды в валюте — нет.
 *
 * @param pvpAttackWinGems    валюта атакующему за победу в PvP
 * @param pvpAttackLossGems   валюта атакующему за поражение в PvP
 * @param pvpDefenseWinGems   валюта защищающемуся за победу в PvP
 * @param initialRating       рейтинг нового игрока
 * @param pvpWinRating        изменение рейтинга атакующего за победу
 * @param pvpLossRating       изменение рейтинга атакующего за поражение
 * @param pvpDefenseWinRating изменение рейтинга защищающегося за победу
 * @param dailyPvpRewardLimit количество PvP-боёв в сутки, за которые начисляется валюта
 * @param dailyBotRewardLimit количество побед над ботами в сутки, за которые начисляется валюта
 * @param dayStartHour        час UTC, с которого начинаются игровые сутки (0–23)
 * @param critChancePercent       шанс критического удара в процентах (0–100)
 * @param critMultiplier          множитель урона критического удара
 * @param botLevels               настроенные уровни ботов; не может быть пустым
 * @param battleCooldownSeconds   кулдаун между боями в секундах
 * @param antiFarmCooldownSeconds окно защиты от фарма одного соперника в секундах
 */
public record BattleConfig(
        int pvpAttackWinGems,
        int pvpAttackLossGems,
        int pvpDefenseWinGems,
        int initialRating,
        int pvpWinRating,
        int pvpLossRating,
        int pvpDefenseWinRating,
        int dailyPvpRewardLimit,
        int dailyBotRewardLimit,
        int dayStartHour,
        int critChancePercent,
        double critMultiplier,
        @NotNull List<BotLevelConfig> botLevels,
        int battleCooldownSeconds,
        int antiFarmCooldownSeconds
) {

    /**
     * Создаёт конфигурацию боёв с проверкой инвариантов.
     *
     * @throws IllegalArgumentException если награды, начальный рейтинг или лимиты
     *                                  отрицательные, час начала суток вне диапазона 0–23,
     *                                  шанс крита вне диапазона 0–100,
     *                                  множитель крита не положительный,
     *                                  кулдауны отрицательные
     *                                  или список уровней ботов пуст
     */
    public BattleConfig {
        if (pvpAttackWinGems < 0 || pvpAttackLossGems < 0 || pvpDefenseWinGems < 0) {
            throw new IllegalArgumentException("PvP gem rewards must be non-negative");
        }
        if (initialRating < 0) {
            throw new IllegalArgumentException("Initial rating must be non-negative");
        }
        if (pvpWinRating < 0) {
            throw new IllegalArgumentException("PvP win rating must be non-negative");
        }
        if (pvpLossRating > 0) {
            throw new IllegalArgumentException("PvP loss rating must be non-positive");
        }
        if (pvpDefenseWinRating < 0) {
            throw new IllegalArgumentException("PvP defense win rating must be non-negative");
        }
        if (dailyPvpRewardLimit < 0 || dailyBotRewardLimit < 0) {
            throw new IllegalArgumentException("Daily reward limits must be non-negative");
        }
        if (dayStartHour < 0 || dayStartHour > 23) {
            throw new IllegalArgumentException("Battle day start hour must be between 0 and 23");
        }
        if (critChancePercent < 0 || critChancePercent > 100) {
            throw new IllegalArgumentException("Critical chance percent must be between 0 and 100");
        }
        if (!Double.isFinite(critMultiplier) || critMultiplier <= 0) {
            throw new IllegalArgumentException("Critical multiplier must be positive");
        }
        Objects.requireNonNull(botLevels, "Bot levels must not be null");
        if (botLevels.isEmpty()) {
            throw new IllegalArgumentException("At least one bot level must be configured");
        }
        if (battleCooldownSeconds < 0) {
            throw new IllegalArgumentException("Battle cooldown must be non-negative");
        }
        if (antiFarmCooldownSeconds < 0) {
            throw new IllegalArgumentException("Anti-farm cooldown must be non-negative");
        }
        botLevels = List.copyOf(botLevels);
    }

    /**
     * Возвращает настройки уровня бота по его номеру.
     *
     * @param level номер уровня, начиная с 1
     * @return настройки уровня или пустой {@link Optional}, если уровня нет
     */
    public @NotNull Optional<BotLevelConfig> findBotLevel(int level) {
        if (level < 1 || level > botLevels.size()) {
            return Optional.empty();
        }
        return Optional.of(botLevels.get(level - 1));
    }

    /**
     * Возвращает конфигурацию боёв по умолчанию.
     *
     * @return конфигурация с тремя уровнями ботов из README
     */
    public static @NotNull BattleConfig defaults() {
        return new BattleConfig(
                100, 20, 30, 1000,
                25, -15, 10,
                10, 5, 0,
                10, 1.5,
                List.of(
                        new BotLevelConfig("Рядовой Гидры", HeroRarity.COMMON, HeroRarity.COMMON, 15, 0),
                        new BotLevelConfig("Капитан Гидры", HeroRarity.RARE, HeroRarity.EPIC, 30, 0),
                        new BotLevelConfig("Красный Череп", HeroRarity.EPIC, HeroRarity.LEGENDARY, 60, 0)
                ),
                30, 3600
        );
    }
}
