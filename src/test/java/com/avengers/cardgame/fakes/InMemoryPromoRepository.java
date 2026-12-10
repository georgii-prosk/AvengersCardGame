package com.avengers.cardgame.fakes;

import com.avengers.cardgame.dto.PromoActivationResult;
import com.avengers.cardgame.exception.AppException;
import com.avengers.cardgame.exception.InvalidPromoException;
import com.avengers.cardgame.exception.PromoAlreadyActivatedException;
import com.avengers.cardgame.exception.PromoCodeAlreadyExistsException;
import com.avengers.cardgame.exception.PromoCodeNotFoundException;
import com.avengers.cardgame.exception.PromoCodeUnavailableException;
import com.avengers.cardgame.exception.UserNotFoundException;
import com.avengers.cardgame.model.PromoCode;
import com.avengers.cardgame.model.PromoReward;
import com.avengers.cardgame.model.User;
import com.avengers.cardgame.repository.PromoRepository;
import org.jetbrains.annotations.NotNull;

import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;

/**
 * Репозиторий промокодов в памяти.
 * <p>
 * Для проверки выдачи наград использует репозитории пользователей и карточек.
 */
public class InMemoryPromoRepository implements PromoRepository {

    /** Промокоды по идентификатору. */
    private final Map<Long, PromoCode> storage = new HashMap<>();

    /** Активации: идентификатор промокода → идентификаторы пользователей. */
    private final Map<Long, Set<Long>> activations = new HashMap<>();

    /** Следующий идентификатор промокода. */
    private long nextId = 1;

    /** Репозиторий пользователей для выдачи валюты и кусочков. */
    private final InMemoryUserRepository userRepository;

    /** Репозиторий карточек для выдачи героев. */
    private final InMemoryUserCardRepository userCardRepository;

    /**
     * @param userRepository     репозиторий пользователей
     * @param userCardRepository репозиторий карточек
     */
    public InMemoryPromoRepository(InMemoryUserRepository userRepository,
                                   InMemoryUserCardRepository userCardRepository) {
        this.userRepository = Objects.requireNonNull(userRepository,
                "User repository must not be null");
        this.userCardRepository = Objects.requireNonNull(userCardRepository,
                "User card repository must not be null");
    }

    @Override
    public synchronized @NotNull Optional<PromoCode> findByCode(@NotNull String code) {
        return storage.values().stream()
                .filter(promoCode -> promoCode.code().equals(code))
                .findFirst()
                .map(this::withActivationCount);
    }

    @Override
    public synchronized boolean existsByCode(@NotNull String code) {
        return storage.values().stream()
                .anyMatch(promoCode -> promoCode.code().equals(code));
    }

    @Override
    public synchronized @NotNull PromoCode create(@NotNull PromoCode promoCode)
            throws PromoCodeAlreadyExistsException {
        if (existsByCode(promoCode.code())) {
            throw new PromoCodeAlreadyExistsException(promoCode.code());
        }
        long id = nextId++;
        PromoCode saved = new PromoCode(
                id,
                promoCode.code(),
                promoCode.activationLimit(),
                promoCode.expiresOn(),
                promoCode.active(),
                promoCode.rewards(),
                0
        );
        storage.put(id, saved);
        return saved;
    }

    @Override
    public synchronized @NotNull List<PromoCode> findAll() {
        return storage.values().stream()
                .sorted(Comparator.comparingLong(PromoCode::id))
                .map(this::withActivationCount)
                .toList();
    }

    @Override
    public synchronized void setActive(long promoCodeId, boolean active)
            throws PromoCodeNotFoundException {
        PromoCode promoCode = storage.get(promoCodeId);
        if (promoCode == null) {
            throw new PromoCodeNotFoundException("id=" + promoCodeId);
        }
        storage.put(promoCodeId, new PromoCode(
                promoCode.id(),
                promoCode.code(),
                promoCode.activationLimit(),
                promoCode.expiresOn(),
                active,
                promoCode.rewards(),
                promoCode.activationCount()
        ));
    }

    @Override
    public @NotNull PromoActivationResult activate(
            long promoCodeId,
            long userId,
            @NotNull List<PromoReward> grantedRewards,
            @NotNull LocalDateTime activatedAt
    ) throws PromoCodeNotFoundException, PromoCodeUnavailableException,
            PromoAlreadyActivatedException, InvalidPromoException, UserNotFoundException {
        Objects.requireNonNull(grantedRewards, "Granted rewards must not be null");
        Objects.requireNonNull(activatedAt, "Activated at must not be null");
        synchronized (userRepository) {
            PromoCode promoCode = storage.get(promoCodeId);
            if (promoCode == null) {
                throw new PromoCodeNotFoundException("id=" + promoCodeId);
            }
            if (!promoCode.active()) {
                throw new PromoCodeUnavailableException(
                        promoCode.code(), PromoCodeUnavailableException.Reason.INACTIVE);
            }
            if (promoCode.expiresOn() != null
                    && activatedAt.toLocalDate().isAfter(promoCode.expiresOn())) {
                throw new PromoCodeUnavailableException(
                        promoCode.code(), PromoCodeUnavailableException.Reason.EXPIRED);
            }
            if (isActivated(promoCodeId, userId)) {
                throw new PromoAlreadyActivatedException(userId, promoCode.code());
            }
            if (promoCode.activationLimit() != 0
                    && activationCountInternal(promoCodeId) >= promoCode.activationLimit()) {
                throw new PromoCodeUnavailableException(
                        promoCode.code(), PromoCodeUnavailableException.Reason.EXHAUSTED);
            }
            if (grantedRewards.isEmpty()) {
                throw new InvalidPromoException("Granted rewards must not be empty");
            }
            for (PromoReward reward : grantedRewards) {
                if (reward instanceof PromoReward.RarityReward) {
                    throw new InvalidPromoException(
                            "Granted rewards must not contain rarity rewards");
                }
            }
            if (userRepository.findByUserId(userId).isEmpty()) {
                throw new UserNotFoundException(userId);
            }

            Map<Long, User> userSnapshot = userRepository.snapshot();
            Map<Long, Map<Long, Integer>> cardSnapshot = userCardRepository.snapshot();
            Map<Long, Set<Long>> activationSnapshot = snapshotActivations();
            try {
                for (PromoReward reward : grantedRewards) {
                    switch (reward) {
                        case PromoReward.Gems gems -> {
                            if (!userRepository.addBalance(userId, gems.amount())) {
                                throw new UserNotFoundException(userId);
                            }
                        }
                        case PromoReward.Shards shards -> {
                            if (userRepository.addShards(userId, shards.amount()).isEmpty()) {
                                throw new UserNotFoundException(userId);
                            }
                        }
                        case PromoReward.HeroReward heroReward ->
                                userCardRepository.addCard(userId, heroReward.hero().id());
                        case PromoReward.RarityReward ignored -> throw new InvalidPromoException(
                                "Granted rewards must not contain rarity rewards");
                    }
                }
                activations.computeIfAbsent(promoCodeId, ignored -> new HashSet<>()).add(userId);
                int balance = userRepository.findBalance(userId)
                        .orElseThrow(() -> new UserNotFoundException(userId));
                int shards = userRepository.findShards(userId)
                        .orElseThrow(() -> new UserNotFoundException(userId));
                return new PromoActivationResult(
                        promoCode.code(), grantedRewards, balance, shards);
            } catch (AppException | RuntimeException exception) {
                restoreActivations(activationSnapshot);
                userRepository.restore(userSnapshot);
                userCardRepository.restore(cardSnapshot);
                throw exception;
            }
        }
    }

    /**
     * Возвращает количество активаций промокода.
     *
     * @param promoCodeId идентификатор промокода
     * @return количество активаций
     */
    public synchronized int activationCount(long promoCodeId) {
        return activationCountInternal(promoCodeId);
    }

    /**
     * Проверяет, активировал ли пользователь промокод.
     *
     * @param promoCodeId идентификатор промокода
     * @param userId      идентификатор пользователя
     * @return {@code true}, если промокод уже активирован
     */
    public synchronized boolean isActivated(long promoCodeId, long userId) {
        return activations.getOrDefault(promoCodeId, Set.of()).contains(userId);
    }

    private int activationCountInternal(long promoCodeId) {
        return activations.getOrDefault(promoCodeId, Set.of()).size();
    }

    private PromoCode withActivationCount(PromoCode promoCode) {
        int count = activationCountInternal(promoCode.id());
        if (count == promoCode.activationCount()) {
            return promoCode;
        }
        return new PromoCode(
                promoCode.id(),
                promoCode.code(),
                promoCode.activationLimit(),
                promoCode.expiresOn(),
                promoCode.active(),
                promoCode.rewards(),
                count
        );
    }

    private Map<Long, Set<Long>> snapshotActivations() {
        Map<Long, Set<Long>> snapshot = new HashMap<>();
        activations.forEach((promoCodeId, users) ->
                snapshot.put(promoCodeId, new HashSet<>(users)));
        return snapshot;
    }

    private void restoreActivations(Map<Long, Set<Long>> snapshot) {
        activations.clear();
        snapshot.forEach((promoCodeId, users) ->
                activations.put(promoCodeId, new HashSet<>(users)));
    }
}
