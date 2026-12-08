package com.avengers.cardgame.fakes;

import com.avengers.cardgame.messaging.CallbackFactory;

/**
 * Фабрика callback-ов для тестов: возвращает действие и аргументы через двоеточие.
 */
public final class FakeCallbacks implements CallbackFactory {

    @Override
    public String callback(String action, String... args) {
        return args.length == 0 ? action : action + ":" + String.join(":", args);
    }
}
