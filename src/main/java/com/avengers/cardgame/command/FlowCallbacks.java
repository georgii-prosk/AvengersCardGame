package com.avengers.cardgame.command;

import com.avengers.cardgame.messaging.CallbackFactory;

/**
 * Фабрика callback-ов, привязанная к конкретной сессии.
 */
public final class FlowCallbacks implements CallbackFactory {

    private final CallbackCodec codec;
    private final String token;

    public FlowCallbacks(CallbackCodec codec, String token) {
        this.codec = codec;
        this.token = token;
    }

    @Override
    public String callback(String action, String... args) {
        return codec.encode(token, action, args);
    }
}
