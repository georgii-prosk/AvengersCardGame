package com.avengers.cardgame.service;

import com.avengers.cardgame.config.PromoConfig;
import com.avengers.cardgame.dto.PromoActivationResult;
import com.avengers.cardgame.exception.InvalidPromoDraftStageException;
import com.avengers.cardgame.exception.InvalidPromoException;
import com.avengers.cardgame.exception.PromoCodeAlreadyExistsException;
import com.avengers.cardgame.exception.PromoDraftNotFoundException;
import com.avengers.cardgame.model.PromoCode;
import com.avengers.cardgame.model.PromoDraft;
import com.avengers.cardgame.model.PromoDraftStage;
import com.avengers.cardgame.model.PromoReward;
import com.avengers.cardgame.service.impl.PromoDraftServiceImpl;
import org.jetbrains.annotations.NotNull;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Тесты для {@link PromoDraftServiceImpl}.
 */
class PromoDraftServiceTest {

    /** Идентификатор администратора. */
    private static final long ADMIN_ID = 1L;

    /** Код промокода для тестов. */
    private static final String CODE = "PROMO_2026";

    /** Дата окончания действия промокода. */
    private static final LocalDate EXPIRES_ON = LocalDate.of(2030, 1, 1);

    /** Фейковый сервис промокодов. */
    private FakePromoService promoService;

    /** Тестируемый сервис. */
    private PromoDraftService service;

    @BeforeEach
    void setUp() {
        promoService = new FakePromoService();
        service = new PromoDraftServiceImpl(promoService, new PromoConfig(3));
    }

    @Test
    @DisplayName("Начинает черновик на шаге кода и нормализует код")
    void startsDraftOnNameStageAndNormalizesCode() throws Exception {
        PromoDraft.NameSelection draft = Assertions.assertInstanceOf(
                PromoDraft.NameSelection.class, service.start(ADMIN_ID, "  promo_2026 "));

        Assertions.assertEquals(ADMIN_ID, draft.adminId());
        Assertions.assertEquals(CODE, draft.code());
    }

    @Test
    @DisplayName("Отклоняет код неверного формата")
    void rejectsInvalidCode() {
        for (String code : List.of("AB", "BAD-CODE", "   ")) {
            Assertions.assertThrows(InvalidPromoException.class,
                    () -> service.start(ADMIN_ID, code));
        }
        Assertions.assertThrows(PromoDraftNotFoundException.class,
                () -> service.get(ADMIN_ID));
    }

    @Test
    @DisplayName("Отклоняет уже существующий код")
    void rejectsExistingCode() {
        promoService.existingCodes.add(CODE);

        PromoCodeAlreadyExistsException exception = Assertions.assertThrows(
                PromoCodeAlreadyExistsException.class,
                () -> service.start(ADMIN_ID, "promo_2026"));
        Assertions.assertEquals(CODE, exception.code());
        Assertions.assertThrows(PromoDraftNotFoundException.class,
                () -> service.get(ADMIN_ID));
    }

    @Test
    @DisplayName("Новый старт заменяет предыдущий черновик")
    void startReplacesPreviousDraft() throws Exception {
        service.start(ADMIN_ID, CODE);
        service.setLimit(ADMIN_ID, 5);

        PromoDraft.NameSelection replaced = Assertions.assertInstanceOf(
                PromoDraft.NameSelection.class, service.start(ADMIN_ID, "NEW_CODE"));

        Assertions.assertEquals("NEW_CODE", replaced.code());
    }

    @Test
    @DisplayName("Лимит переводит черновик на шаг срока")
    void limitMovesToExpiryStage() throws Exception {
        PromoDraft.LimitSelection draft = startAndSetLimit(5);

        Assertions.assertEquals(5, draft.activationLimit());
        Assertions.assertEquals(CODE, draft.code());
    }

    @Test
    @DisplayName("Нулевой лимит означает отсутствие ограничения")
    void zeroLimitIsAllowed() throws Exception {
        PromoDraft.LimitSelection draft = startAndSetLimit(0);

        Assertions.assertEquals(0, draft.activationLimit());
    }

    @Test
    @DisplayName("Отклоняет отрицательный лимит")
    void rejectsNegativeLimit() throws Exception {
        service.start(ADMIN_ID, CODE);

        Assertions.assertThrows(InvalidPromoException.class,
                () -> service.setLimit(ADMIN_ID, -1));
        Assertions.assertInstanceOf(PromoDraft.NameSelection.class,
                service.get(ADMIN_ID));
    }

    @Test
    @DisplayName("Не даёт задать лимит не на том шаге")
    void rejectsLimitOnWrongStage() throws Exception {
        service.start(ADMIN_ID, CODE);
        service.setLimit(ADMIN_ID, 5);

        InvalidPromoDraftStageException exception = Assertions.assertThrows(
                InvalidPromoDraftStageException.class,
                () -> service.setLimit(ADMIN_ID, 10));
        Assertions.assertEquals(PromoDraftStage.LIMIT, exception.expected());
        Assertions.assertEquals(PromoDraftStage.EXPIRY, exception.actual());
    }

    @Test
    @DisplayName("Срок переводит черновик на шаг наград")
    void expiryMovesToRewardsStage() throws Exception {
        PromoDraft.ExpirationSelection draft = startAndSetExpiry();

        Assertions.assertEquals(EXPIRES_ON, draft.expiresOn());
        Assertions.assertEquals(5, draft.activationLimit());
    }

    @Test
    @DisplayName("Не даёт задать срок не на том шаге")
    void rejectsExpiryOnWrongStage() throws Exception {
        service.start(ADMIN_ID, CODE);

        Assertions.assertThrows(InvalidPromoDraftStageException.class,
                () -> service.setExpiry(ADMIN_ID, EXPIRES_ON));
    }

    @Test
    @DisplayName("Добавляет награды и остаётся на шаге наград")
    void addsRewards() throws Exception {
        startAndSetExpiry();

        service.addReward(ADMIN_ID, new PromoReward.Gems(100));
        PromoDraft.RewardsSelection draft = Assertions.assertInstanceOf(
                PromoDraft.RewardsSelection.class,
                service.addReward(ADMIN_ID, new PromoReward.Shards(50)));

        Assertions.assertEquals(
                List.of(new PromoReward.Gems(100), new PromoReward.Shards(50)),
                draft.rewards().toList());
    }

    @Test
    @DisplayName("Не даёт добавить больше наград, чем разрешено")
    void rejectsTooManyRewards() throws Exception {
        PromoDraftService limitedService =
                new PromoDraftServiceImpl(promoService, new PromoConfig(2));
        limitedService.start(ADMIN_ID, CODE);
        limitedService.setLimit(ADMIN_ID, 5);
        limitedService.setExpiry(ADMIN_ID, EXPIRES_ON);
        limitedService.addReward(ADMIN_ID, new PromoReward.Gems(100));
        limitedService.addReward(ADMIN_ID, new PromoReward.Shards(50));

        Assertions.assertThrows(InvalidPromoException.class,
                () -> limitedService.addReward(ADMIN_ID, new PromoReward.Gems(10)));
    }

    @Test
    @DisplayName("Не даёт добавить награду не на том шаге")
    void rejectsRewardOnWrongStage() throws Exception {
        startAndSetLimit(5);

        Assertions.assertThrows(InvalidPromoDraftStageException.class,
                () -> service.addReward(ADMIN_ID, new PromoReward.Gems(100)));
    }

    @Test
    @DisplayName("Не даёт завершить черновик без наград")
    void finishRequiresAtLeastOneReward() throws Exception {
        startAndSetExpiry();

        Assertions.assertThrows(InvalidPromoException.class,
                () -> service.finish(ADMIN_ID));
        Assertions.assertInstanceOf(PromoDraft.ExpirationSelection.class,
                service.get(ADMIN_ID));
    }

    @Test
    @DisplayName("Завершение переводит черновик на подтверждение")
    void finishMovesToConfirmationStage() throws Exception {
        startAndAddReward();

        PromoDraft.Confirmation draft = Assertions.assertInstanceOf(
                PromoDraft.Confirmation.class, service.finish(ADMIN_ID));

        Assertions.assertEquals(
                List.of(new PromoReward.Gems(100)), draft.rewards().toList());
    }

    @Test
    @DisplayName("Не даёт завершить черновик не на том шаге")
    void rejectsFinishOnWrongStage() throws Exception {
        service.start(ADMIN_ID, CODE);

        Assertions.assertThrows(InvalidPromoDraftStageException.class,
                () -> service.finish(ADMIN_ID));
    }

    @Test
    @DisplayName("Возврат с шага срока ведёт к выбору кода")
    void backFromExpiryMovesToName() throws Exception {
        startAndSetLimit(5);

        PromoDraft.NameSelection draft = Assertions.assertInstanceOf(
                PromoDraft.NameSelection.class, service.back(ADMIN_ID));

        Assertions.assertEquals(CODE, draft.code());
    }

    @Test
    @DisplayName("Возврат с шага наград ведёт к сроку и сохраняет награды")
    void backFromRewardsMovesToExpiry() throws Exception {
        startAndAddReward();

        PromoDraft.ExpirationSelection draft = Assertions.assertInstanceOf(
                PromoDraft.ExpirationSelection.class, service.back(ADMIN_ID));

        Assertions.assertEquals(List.of(new PromoReward.Gems(100)), draft.rewards());
    }

    @Test
    @DisplayName("Возврат с подтверждения ведёт к наградам")
    void backFromConfirmationMovesToRewards() throws Exception {
        startAndFinish();

        Assertions.assertInstanceOf(PromoDraft.RewardsSelection.class,
                service.back(ADMIN_ID));
    }

    @Test
    @DisplayName("С первого шага вернуться нельзя")
    void rejectsBackFromName() throws Exception {
        service.start(ADMIN_ID, CODE);

        Assertions.assertThrows(InvalidPromoDraftStageException.class,
                () -> service.back(ADMIN_ID));
    }

    @Test
    @DisplayName("Подтверждение создаёт промокод и удаляет черновик")
    void confirmCreatesPromoAndRemovesDraft() throws Exception {
        PromoDraft.Confirmation draft = startAndFinish();

        PromoCode created = service.confirm(ADMIN_ID);

        Assertions.assertEquals(CODE, created.code());
        Assertions.assertEquals(draft, promoService.lastDraft);
        Assertions.assertThrows(PromoDraftNotFoundException.class,
                () -> service.get(ADMIN_ID));
    }

    @Test
    @DisplayName("При ошибке создания черновик остаётся на подтверждении")
    void confirmKeepsDraftWhenCreationFails() throws Exception {
        startAndFinish();
        promoService.createError = new PromoCodeAlreadyExistsException(CODE);

        PromoCodeAlreadyExistsException exception = Assertions.assertThrows(
                PromoCodeAlreadyExistsException.class,
                () -> service.confirm(ADMIN_ID));
        Assertions.assertEquals(CODE, exception.code());
        Assertions.assertInstanceOf(PromoDraft.Confirmation.class,
                service.get(ADMIN_ID));
    }

    @Test
    @DisplayName("Отмена удаляет черновик и безопасна без него")
    void cancelRemovesDraft() throws Exception {
        service.start(ADMIN_ID, CODE);

        service.cancel(ADMIN_ID);
        Assertions.assertThrows(PromoDraftNotFoundException.class,
                () -> service.get(ADMIN_ID));

        service.cancel(ADMIN_ID);
    }

    @Test
    @DisplayName("Получение черновика без старта даёт ошибку")
    void getWithoutDraftThrows() {
        PromoDraftNotFoundException exception = Assertions.assertThrows(
                PromoDraftNotFoundException.class, () -> service.get(ADMIN_ID));

        Assertions.assertEquals(ADMIN_ID, exception.adminId());
    }

    @Test
    @DisplayName("Черновики разных администраторов независимы")
    void draftsAreIsolatedByAdmin() throws Exception {
        long secondAdminId = 2L;
        service.start(ADMIN_ID, CODE);
        service.start(secondAdminId, "SECOND_CODE");
        service.setLimit(ADMIN_ID, 5);

        PromoDraft.LimitSelection first = Assertions.assertInstanceOf(
                PromoDraft.LimitSelection.class, service.get(ADMIN_ID));
        PromoDraft.NameSelection second = Assertions.assertInstanceOf(
                PromoDraft.NameSelection.class, service.get(secondAdminId));

        Assertions.assertEquals(5, first.activationLimit());
        Assertions.assertEquals("SECOND_CODE", second.code());
    }

    private PromoDraft.LimitSelection startAndSetLimit(int limit) throws Exception {
        service.start(ADMIN_ID, CODE);
        return Assertions.assertInstanceOf(
                PromoDraft.LimitSelection.class, service.setLimit(ADMIN_ID, limit));
    }

    private PromoDraft.ExpirationSelection startAndSetExpiry() throws Exception {
        startAndSetLimit(5);
        return Assertions.assertInstanceOf(
                PromoDraft.ExpirationSelection.class,
                service.setExpiry(ADMIN_ID, EXPIRES_ON));
    }

    private void startAndAddReward() throws Exception {
        startAndSetExpiry();
        service.addReward(ADMIN_ID, new PromoReward.Gems(100));
    }

    private PromoDraft.Confirmation startAndFinish() throws Exception {
        startAndAddReward();
        return Assertions.assertInstanceOf(
                PromoDraft.Confirmation.class, service.finish(ADMIN_ID));
    }

    /**
     * Фейковый сервис промокодов для тестов мастера.
     */
    private static final class FakePromoService implements PromoService {

        private final Set<String> existingCodes = new HashSet<>();
        private PromoDraft lastDraft;
        private PromoCodeAlreadyExistsException createError;

        @Override
        public boolean exists(@NotNull String code) {
            return existingCodes.contains(code);
        }

        @Override
        public @NotNull PromoCode create(@NotNull PromoDraft draft)
                throws PromoCodeAlreadyExistsException {
            lastDraft = draft;
            if (createError != null) {
                throw createError;
            }
            if (!(draft instanceof PromoDraft.Confirmation confirmation)) {
                throw new IllegalStateException("Draft must be confirmed");
            }
            return confirmation.build();
        }

        @Override
        public @NotNull PromoActivationResult activate(long userId, @NotNull String code) {
            throw new UnsupportedOperationException("Not used in draft tests");
        }

        @Override
        public @NotNull List<PromoCode> list() {
            throw new UnsupportedOperationException("Not used in draft tests");
        }

        @Override
        public void setActive(@NotNull String code, boolean active) {
            throw new UnsupportedOperationException("Not used in draft tests");
        }
    }
}
