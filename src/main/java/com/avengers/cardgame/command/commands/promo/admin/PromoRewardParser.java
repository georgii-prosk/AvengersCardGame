package com.avengers.cardgame.command.commands.promo.admin;

import com.avengers.cardgame.exception.InvalidPromoException;
import com.avengers.cardgame.model.Hero;
import com.avengers.cardgame.model.HeroRarity;
import com.avengers.cardgame.model.PromoReward;
import com.avengers.cardgame.repository.HeroRepository;

import java.util.Locale;
import java.util.Objects;

/**
 * Разбирает текстовое описание награды промокода.
 */
public final class PromoRewardParser {

    private final HeroRepository heroRepository;

    /**
     * @param heroRepository репозиторий героев
     */
    public PromoRewardParser(HeroRepository heroRepository) {
        this.heroRepository = Objects.requireNonNull(heroRepository,
                "Hero repository must not be null");
    }

    /**
     * Разбирает награду вида {@code тип:значение}.
     *
     * @param raw текст награды
     * @return награда
     * @throws InvalidPromoException если формат или значение некорректны
     */
    public PromoReward parse(String raw) throws InvalidPromoException {
        int separator = raw.indexOf(':');
        if (separator < 0) {
            throw new InvalidPromoException(
                    "Награда должна быть в формате тип:значение.");
        }
        String type = raw.substring(0, separator).trim().toLowerCase(Locale.ROOT);
        String value = raw.substring(separator + 1).trim();
        try {
            return switch (type) {
                case "gems" -> new PromoReward.Gems(parsePositiveInt(value));
                case "shards" -> new PromoReward.Shards(parsePositiveInt(value));
                case "hero" -> {
                    Hero hero = heroRepository.findById(Long.parseLong(value)).orElse(null);
                    if (hero == null) {
                        throw new InvalidPromoException("Герой не найден: " + value);
                    }
                    yield new PromoReward.HeroReward(hero);
                }
                case "rarity" -> new PromoReward.RarityReward(
                        HeroRarity.valueOf(value.toUpperCase(Locale.ROOT)));
                default -> throw new InvalidPromoException(
                        "Неизвестный тип награды: " + type);
            };
        } catch (IllegalArgumentException exception) {
            throw new InvalidPromoException("Некорректная награда: " + raw, exception);
        }
    }

    private int parsePositiveInt(String value) {
        int amount = Integer.parseInt(value);
        if (amount <= 0) {
            throw new IllegalArgumentException("Amount must be positive");
        }
        return amount;
    }
}
