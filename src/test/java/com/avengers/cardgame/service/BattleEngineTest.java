package com.avengers.cardgame.service;

import com.avengers.cardgame.fakes.ScriptedRandom;
import com.avengers.cardgame.model.BattleResult;
import com.avengers.cardgame.model.BattleRound;
import com.avengers.cardgame.model.BattleSide;
import com.avengers.cardgame.model.Hero;
import com.avengers.cardgame.model.HeroRarity;
import com.avengers.cardgame.service.impl.BattleEngineImpl;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

/**
 * Тесты для {@link BattleEngineImpl}.
 */
class BattleEngineTest {

    private static final Hero BALANCED = hero(
            1L, "Balanced", 10, 10, 10);
    private static final Hero HIGH_ATTACK = hero(
            2L, "HighAttack", 11, 10, 10);
    private static final Hero HIGH_DEFENSE = hero(
            3L, "HighDefense", 10, 14, 7);
    private static final Hero FRAGILE = hero(
            4L, "Fragile", 10, 10, 4);
    private static final Hero NO_ATTACK = hero(
            5L, "NoAttack", 0, 100, 1);

    @Test
    @DisplayName("Проводит три раунда в порядке слотов")
    void fightsThreeRoundsInSlotOrder() {
        BattleEngine engine = engine(0, 1.5);

        BattleResult result = engine.fight(
                List.of(BALANCED, HIGH_ATTACK, HIGH_DEFENSE),
                List.of(HIGH_DEFENSE, BALANCED, HIGH_ATTACK));

        Assertions.assertEquals(BattleResult.ROUND_COUNT, result.rounds().size());
        for (int index = 0; index < BattleResult.ROUND_COUNT; index++) {
            BattleRound round = result.rounds().get(index);
            Assertions.assertEquals(index + 1, round.slot());
        }
        Assertions.assertEquals(BALANCED, result.rounds().getFirst().attacker());
        Assertions.assertEquals(HIGH_DEFENSE, result.rounds().getFirst().defender());
    }

    @Test
    @DisplayName("Первой бьёт карточка с большим ATK")
    void higherAttackStrikesFirst() {
        BattleResult result = engine(0, 1.5).fight(
                three(BALANCED), three(HIGH_ATTACK));

        Assertions.assertEquals(BattleSide.DEFENDER, result.winner());
        Assertions.assertEquals(0, result.attackerWins());
    }

    @Test
    @DisplayName("При равном ATK первой бьёт карточка атакующего")
    void equalAttackGivesFirstStrikeToAttacker() {
        BattleResult result = engine(0, 1.5).fight(
                three(BALANCED), three(BALANCED));

        Assertions.assertEquals(BattleSide.ATTACKER, result.winner());
        Assertions.assertEquals(BattleResult.ROUND_COUNT, result.attackerWins());
    }

    @Test
    @DisplayName("Критический удар может изменить исход раунда")
    void criticalHitChangesRoundOutcome() {
        BattleResult withoutCrit = engine(0, 1.5).fight(
                three(BALANCED), three(HIGH_DEFENSE));
        BattleResult withCrit = engine(100, 1.5).fight(
                three(BALANCED), three(HIGH_DEFENSE));

        Assertions.assertEquals(BattleSide.DEFENDER, withoutCrit.winner());
        Assertions.assertEquals(BattleSide.ATTACKER, withCrit.winner());
    }

    @Test
    @DisplayName("Критический урон округляется вниз")
    void criticalDamageIsRoundedDown() {
        BattleResult result = engine(100, 1.5).fight(
                three(FRAGILE), three(HIGH_DEFENSE));

        // Базовый урон 3, крит 3 * 1.5 = 4.5 -> 4. Защищающийся выживает
        // с 1 HP и убивает хрупкого атакующего ответным критом.
        Assertions.assertEquals(BattleSide.DEFENDER, result.winner());
    }

    @Test
    @DisplayName("Урон учитывает половину защиты")
    void damageUsesHalfDefense() {
        Hero defender = hero(6L, "Defender", 10, 14, 4);

        BattleResult result = engine(0, 1.5).fight(
                three(BALANCED), three(defender));

        // Урон атакующего: 10 - 14 / 2 = 3, поэтому он успевает убить
        // защищающегося до третьего удара.
        Assertions.assertEquals(BattleSide.ATTACKER, result.winner());
    }

    @Test
    @DisplayName("Минимальный урон за удар равен единице")
    void damageIsAtLeastOne() {
        BattleResult result = engine(0, 1.5).fight(
                three(NO_ATTACK), three(NO_ATTACK));

        Assertions.assertEquals(BattleSide.ATTACKER, result.winner());
    }

    @Test
    @DisplayName("Не принимает колоду не из трёх карточек")
    void rejectsDeckWithWrongSize() {
        BattleEngine engine = engine(0, 1.5);

        Assertions.assertThrows(IllegalArgumentException.class,
                () -> engine.fight(List.of(BALANCED, BALANCED),
                        List.of(BALANCED, BALANCED, BALANCED)));
        Assertions.assertThrows(IllegalArgumentException.class,
                () -> engine.fight(List.of(BALANCED, BALANCED, BALANCED),
                        List.of(BALANCED, BALANCED, BALANCED, BALANCED)));
    }

    @Test
    @SuppressWarnings("DataFlowIssue")
    @DisplayName("Не принимает null вместо колоды")
    void rejectsNullDeck() {
        BattleEngine engine = engine(0, 1.5);

        Assertions.assertThrows(NullPointerException.class,
                () -> engine.fight(null, three(BALANCED)));
        Assertions.assertThrows(NullPointerException.class,
                () -> engine.fight(three(BALANCED), null));
    }

    @Test
    @DisplayName("Проверяет параметры движка")
    void validatesEngineParameters() {
        Assertions.assertThrows(IllegalArgumentException.class,
                () -> engine(-1, 1.5));
        Assertions.assertThrows(IllegalArgumentException.class,
                () -> engine(101, 1.5));
        Assertions.assertThrows(IllegalArgumentException.class,
                () -> engine(10, 0));
        Assertions.assertThrows(NullPointerException.class,
                () -> new BattleEngineImpl(10, 1.5, null));
    }

    private BattleEngine engine(int critChancePercent, double critMultiplier) {
        return new BattleEngineImpl(critChancePercent, critMultiplier, new ScriptedRandom());
    }

    private static List<Hero> three(Hero hero) {
        return List.of(hero, hero, hero);
    }

    private static Hero hero(long id, String name, int attack, int defense, int health) {
        return new Hero(id, name, HeroRarity.COMMON, attack, defense, health, "");
    }
}
