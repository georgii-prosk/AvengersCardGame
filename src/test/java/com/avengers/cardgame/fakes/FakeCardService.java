package com.avengers.cardgame.fakes;

import com.avengers.cardgame.config.GameConfig;
import com.avengers.cardgame.config.TestGameConfig;
import com.avengers.cardgame.model.Hero;
import com.avengers.cardgame.model.HeroRarity;
import com.avengers.cardgame.service.CardService;
import com.avengers.cardgame.service.CraftResult;
import com.avengers.cardgame.service.DailyRewardResult;
import com.avengers.cardgame.service.DisassembleResult;
import com.avengers.cardgame.service.Success;
import org.jetbrains.annotations.NotNull;

import java.util.List;

/**
 * Фейковый сервис карточек: выдаёт заданных героев.
 */
public class FakeCardService implements CardService {

    /** Герои, которые возвращает фейк. */
    private final List<Hero> heroes;

    /** Конфигурация со значениями экономики по умолчанию. */
    private final GameConfig defaultConfig = new TestGameConfig().defaultConfig();

    /**
     * @param heroes герои, которые будет возвращать фейк
     */
    public FakeCardService(List<Hero> heroes) {
        this.heroes = List.copyOf(heroes);
    }

    @Override
    public DailyRewardResult grantDaily(long userId) {
        return new Success(heroes);
    }

    @Override
    public DisassembleResult disassemble(long userId, long heroId, int count) {
        return new DisassembleResult(firstHero(), count, count, count);
    }

    @Override
    public @NotNull CraftResult craft(long userId, @NotNull HeroRarity rarity) {
        int craftCost = defaultConfig.rarity(rarity).craftCost();
        return new CraftResult(firstHero(), craftCost, 0);
    }

    /**
     * @return первый герой из заданных
     */
    private Hero firstHero() {
        if (heroes.isEmpty()) {
            throw new IllegalStateException("FakeCardService has no heroes");
        }
        return heroes.getFirst();
    }
}
