package com.avengers.cardgame.service.impl;

import com.avengers.cardgame.dto.PromoActivationResult;
import com.avengers.cardgame.exception.InvalidPromoException;
import com.avengers.cardgame.exception.PromoAlreadyActivatedException;
import com.avengers.cardgame.exception.PromoCodeAlreadyExistsException;
import com.avengers.cardgame.exception.PromoCodeNotFoundException;
import com.avengers.cardgame.exception.PromoCodeUnavailableException;
import com.avengers.cardgame.exception.UserNotFoundException;
import com.avengers.cardgame.model.Hero;
import com.avengers.cardgame.model.HeroRarity;
import com.avengers.cardgame.model.PromoCode;
import com.avengers.cardgame.model.PromoDraft;
import com.avengers.cardgame.model.PromoReward;
import com.avengers.cardgame.repository.PromoRepository;
import com.avengers.cardgame.service.HeroService;
import com.avengers.cardgame.service.PromoService;
import org.jetbrains.annotations.NotNull;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.regex.Pattern;

/**
 * Реализация {@link PromoService} на основе {@link PromoRepository}.
 */
public class PromoServiceImpl implements PromoService {

    /** Допустимый формат кода промокода. */
    private static final Pattern CODE_PATTERN = Pattern.compile("^[A-Z0-9_]{4,32}$");

    /** Репозиторий промокодов. */
    private final PromoRepository promoRepository;

    /** Сервис героев для случайных наград. */
    private final HeroService heroService;

    /** Источник времени. */
    private final Clock clock;

    /**
     * @param promoRepository репозиторий промокодов
     * @param heroService     сервис героев
     * @param clock           источник времени
     */
    public PromoServiceImpl(PromoRepository promoRepository, HeroService heroService, Clock clock) {
        this.promoRepository = Objects.requireNonNull(promoRepository,
                "Promo repository must not be null");
        this.heroService = Objects.requireNonNull(heroService, "Hero service must not be null");
        this.clock = Objects.requireNonNull(clock, "Clock must not be null");
    }

    @Override
    public @NotNull PromoActivationResult activate(long userId, @NotNull String code)
            throws InvalidPromoException, PromoCodeNotFoundException,
            PromoCodeUnavailableException, PromoAlreadyActivatedException, UserNotFoundException {
        String normalizedCode = normalizeCode(code);
        validateCode(normalizedCode);
        PromoCode promoCode = promoRepository.findByCode(normalizedCode)
                .orElseThrow(() -> new PromoCodeNotFoundException(normalizedCode));
        ensureActiveAndNotExpired(promoCode);

        List<PromoReward> grantedRewards = new ArrayList<>();
        for (PromoReward reward : promoCode.rewards()) {
            grantedRewards.add(resolveReward(reward));
        }

        return promoRepository.activate(
                promoCode.id(), userId, grantedRewards, LocalDateTime.now(clock));
    }

    @Override
    public @NotNull PromoCode create(@NotNull PromoDraft draft)
            throws InvalidPromoException, PromoCodeAlreadyExistsException {
        Objects.requireNonNull(draft, "Promo draft must not be null");
        if (!(draft instanceof PromoDraft.Confirmation confirmation)) {
            throw new InvalidPromoException("Promo draft must be confirmed");
        }
        String code = normalizeCode(confirmation.code());
        validateCode(code);
        PromoCode promoCode = new PromoCode(
                0L,
                code,
                confirmation.activationLimit(),
                confirmation.expiresOn(),
                true,
                confirmation.rewards().toList(),
                0
        );
        return promoRepository.create(promoCode);
    }

    @Override
    public @NotNull List<PromoCode> list() {
        return promoRepository.findAll();
    }

    @Override
    public void setActive(@NotNull String code, boolean active)
            throws PromoCodeNotFoundException {
        String normalizedCode = normalizeCode(code);
        PromoCode promoCode = promoRepository.findByCode(normalizedCode)
                .orElseThrow(() -> new PromoCodeNotFoundException(normalizedCode));
        promoRepository.setActive(promoCode.id(), active);
    }

    @Override
    public boolean exists(@NotNull String code) {
        return promoRepository.existsByCode(normalizeCode(code));
    }

    /**
     * Проверяет, что промокод включён и не истёк.
     * <p>
     * Лимит и повторную активацию проверяет репозиторий, чтобы не подменять
     * ошибку повторной активации ошибкой исчерпанного лимита.
     *
     * @param promoCode промокод
     * @throws PromoCodeUnavailableException если промокод отключён или истёк
     */
    private void ensureActiveAndNotExpired(PromoCode promoCode)
            throws PromoCodeUnavailableException {
        if (!promoCode.active()) {
            throw new PromoCodeUnavailableException(
                    promoCode.code(), PromoCodeUnavailableException.Reason.INACTIVE);
        }
        if (promoCode.expiresOn() != null
                && LocalDate.now(clock).isAfter(promoCode.expiresOn())) {
            throw new PromoCodeUnavailableException(
                    promoCode.code(), PromoCodeUnavailableException.Reason.EXPIRED);
        }
    }

    /**
     * Заменяет случайную награду на конкретного героя.
     *
     * @param reward награда промокода
     * @return конкретная награда
     * @throws InvalidPromoException если героя нужной редкости нет
     */
    private PromoReward resolveReward(PromoReward reward) throws InvalidPromoException {
        if (reward instanceof PromoReward.RarityReward(HeroRarity rarity)) {
            Hero hero = heroService.getRandomHero(rarity)
                    .orElseThrow(() -> new InvalidPromoException(
                            "No heroes of rarity " + rarity));
            return new PromoReward.HeroReward(hero);
        }
        return reward;
    }

    /**
     * Приводит код к верхнему регистру.
     *
     * @param code исходный код
     * @return нормализованный код
     */
    private static String normalizeCode(String code) {
        Objects.requireNonNull(code, "Promo code must not be null");
        return code.trim().toUpperCase(Locale.ROOT);
    }

    /**
     * Проверяет формат кода.
     *
     * @param code нормализованный код
     * @throws InvalidPromoException если код не соответствует формату
     */
    private static void validateCode(String code) throws InvalidPromoException {
        if (!CODE_PATTERN.matcher(code).matches()) {
            throw new InvalidPromoException("Invalid promo code: " + code);
        }
    }
}
