package com.avengers.cardgame.service.impl;

import com.avengers.cardgame.model.BattleResult;
import com.avengers.cardgame.model.BattleRound;
import com.avengers.cardgame.model.BattleSide;
import com.avengers.cardgame.model.Deck;
import com.avengers.cardgame.model.Hero;
import com.avengers.cardgame.service.BattleEngine;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Random;

/**
 * Реализация {@link BattleEngine}.
 * <p>
 * Каждый раунд — дуэль «слот против слота». Первой бьёт карточка
 * с большим {@code ATK}; при равенстве — карточка атакующего.
 * Урон удара: {@code max(1, ATK - DEF / 2)}. Критический удар
 * умножает урон на настроенный множитель с округлением вниз.
 * Здоровье в каждом раунде начинается заново.
 */
public class BattleEngineImpl implements BattleEngine {

    private final int critChancePercent;
    private final double critMultiplier;
    private final Random random;

    /**
     * @param critChancePercent шанс критического удара в процентах
     * @param critMultiplier    множитель критического удара
     * @param random            источник случайности
     */
    public BattleEngineImpl(int critChancePercent, double critMultiplier, Random random) {
        if (critChancePercent < 0 || critChancePercent > 100) {
            throw new IllegalArgumentException("Critical chance must be between 0 and 100");
        }
        if (!Double.isFinite(critMultiplier) || critMultiplier <= 0) {
            throw new IllegalArgumentException("Critical multiplier must be positive");
        }
        this.critChancePercent = critChancePercent;
        this.critMultiplier = critMultiplier;
        this.random = Objects.requireNonNull(random, "Random must not be null");
    }

    @Override
    public @NotNull BattleResult fight(
            @NotNull List<Hero> attackerDeck,
            @NotNull List<Hero> defenderDeck
    ) {
        Objects.requireNonNull(attackerDeck, "Attacker deck must not be null");
        Objects.requireNonNull(defenderDeck, "Defender deck must not be null");
        if (attackerDeck.size() != Deck.SLOT_COUNT
                || defenderDeck.size() != Deck.SLOT_COUNT) {
            throw new IllegalArgumentException(
                    "Both decks must contain exactly " + Deck.SLOT_COUNT + " heroes");
        }

        List<BattleRound> rounds = new ArrayList<>(Deck.SLOT_COUNT);
        for (int index = 0; index < Deck.SLOT_COUNT; index++) {
            Hero attacker = attackerDeck.get(index);
            Hero defender = defenderDeck.get(index);
            BattleSide winner = duel(attacker, defender);
            rounds.add(new BattleRound(index + 1, attacker, defender, winner));
        }
        return new BattleResult(rounds);
    }

    /**
     * Проводит дуэль двух карточек.
     *
     * @param attacker карточка атакующего
     * @param defender карточка защищающегося
     * @return сторона, выигравшая дуэль
     */
    private BattleSide duel(Hero attacker, Hero defender) {
        int attackerHealth = attacker.health();
        int defenderHealth = defender.health();
        boolean attackerTurn = attacker.attack() >= defender.attack();

        while (attackerHealth > 0 && defenderHealth > 0) {
            if (attackerTurn) {
                defenderHealth -= damage(attacker, defender);
            } else {
                attackerHealth -= damage(defender, attacker);
            }
            attackerTurn = !attackerTurn;
        }
        return attackerHealth > 0 ? BattleSide.ATTACKER : BattleSide.DEFENDER;
    }

    /**
     * Считает урон одного удара.
     *
     * @param attacker бьющая карточка
     * @param defender защищающаяся карточка
     * @return урон, не меньше 1
     */
    private int damage(Hero attacker, Hero defender) {
        int baseDamage = Math.max(1, attacker.attack() - defender.defense() / 2);
        if (!isCritical()) {
            return baseDamage;
        }
        return Math.max(1, (int) (baseDamage * critMultiplier));
    }

    /**
     * Бросает критический удар.
     *
     * @return {@code true}, если удар критический
     */
    private boolean isCritical() {
        if (critChancePercent == 0) {
            return false;
        }
        if (critChancePercent == 100) {
            return true;
        }
        return random.nextInt(100) < critChancePercent;
    }
}
