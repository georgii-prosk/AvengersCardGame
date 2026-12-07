package com.avengers.cardgame.command;

import java.util.Arrays;
import java.util.List;
import java.util.Optional;

/**
 * Кодирует и декодирует callback-данные сценария.
 */
public final class CallbackCodec {

    private final String prefix = "f";
    private final String separator = ":";

    /**
     * Кодирует callback-данные.
     */
    public String encode(String token, String action, String... args) {
        StringBuilder result = new StringBuilder(prefix)
                .append(separator).append(token)
                .append(separator).append(action);
        for (String arg : args) {
            result.append(separator).append(arg);
        }
        return result.toString();
    }

    /**
     * Декодирует callback-данные.
     */
    public Optional<CallbackData> decode(String data) {
        if (data == null || !data.startsWith(prefix + separator)) {
            return Optional.empty();
        }

        String[] parts = data.split(separator, -1);
        if (parts.length < 3 || parts[1].isBlank() || parts[2].isBlank()) {
            return Optional.empty();
        }

        List<String> args = Arrays.asList(parts).subList(3, parts.length);
        return Optional.of(new CallbackData(parts[1], parts[2], args));
    }
}
