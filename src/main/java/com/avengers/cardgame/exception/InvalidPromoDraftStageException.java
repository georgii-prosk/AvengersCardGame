package com.avengers.cardgame.exception;

import com.avengers.cardgame.model.PromoDraftStage;

/**
 * Доменная ошибка: действие мастера промокода вызвано не на том шаге.
 */
public class InvalidPromoDraftStageException extends AppException {

    /** Ожидаемый шаг. */
    private final PromoDraftStage expected;

    /** Фактический шаг. */
    private final PromoDraftStage actual;

    /**
     * @param expected ожидаемый шаг
     * @param actual   фактический шаг
     */
    public InvalidPromoDraftStageException(PromoDraftStage expected, PromoDraftStage actual) {
        super("Invalid promo draft stage: expected=" + expected + ", actual=" + actual);
        this.expected = expected;
        this.actual = actual;
    }

    /**
     * @return ожидаемый шаг
     */
    public PromoDraftStage expected() {
        return expected;
    }

    /**
     * @return фактический шаг
     */
    public PromoDraftStage actual() {
        return actual;
    }
}
