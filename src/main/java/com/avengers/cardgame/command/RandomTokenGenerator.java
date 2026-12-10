package com.avengers.cardgame.command;

import java.security.SecureRandom;

/**
 * Генерирует короткие токены из строчных латинских букв и цифр.
 */
public final class RandomTokenGenerator implements TokenGenerator {

    private final SecureRandom random;

    public RandomTokenGenerator(SecureRandom random) {
        this.random = random;
    }

    @Override
    public String next() {
        String alphabet = "0123456789abcdefghijklmnopqrstuvwxyz";
        int length = 8;
        StringBuilder token = new StringBuilder(length);
        for (int i = 0; i < length; i++) {
            token.append(alphabet.charAt(random.nextInt(alphabet.length())));
        }
        return token.toString();
    }
}
