package com.avengers.cardgame.command;

import java.net.URLDecoder;
import java.net.URLEncoder;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * Кодирует и декодирует callback-данные сценария.
 */
public final class CallbackCodec {

    private static final String PREFIX = "f";
    private static final String SEPARATOR = ":";
    private static final Charset UTF_8 = StandardCharsets.UTF_8;
    private static final int MAX_CALLBACK_BYTES = 64;

    /**
     * Кодирует callback-данные.
     *
     * @throws IllegalArgumentException если итоговые данные превышают лимит Telegram
     */
    public String encode(String token, String action, String... args) {
        StringBuilder result = new StringBuilder(PREFIX)
                .append(SEPARATOR).append(escape(token))
                .append(SEPARATOR).append(escape(action));
        for (String arg : args) {
            result.append(SEPARATOR).append(escape(arg));
        }
        String encoded = result.toString();
        if (encoded.getBytes(UTF_8).length > MAX_CALLBACK_BYTES) {
            throw new IllegalArgumentException(
                    "Callback data must not exceed " + MAX_CALLBACK_BYTES + " bytes");
        }
        return encoded;
    }

    /**
     * Декодирует callback-данные.
     */
    public Optional<CallbackData> decode(String data) {
        if (data == null || !data.startsWith(PREFIX + SEPARATOR)) {
            return Optional.empty();
        }

        String[] parts = data.split(SEPARATOR, -1);
        if (parts.length < 3 || parts[1].isBlank() || parts[2].isBlank()) {
            return Optional.empty();
        }

        try {
            List<String> args = Arrays.stream(parts, 3, parts.length)
                    .map(this::unescape)
                    .toList();
            return Optional.of(new CallbackData(
                    unescape(parts[1]), unescape(parts[2]), args));
        } catch (IllegalArgumentException exception) {
            return Optional.empty();
        }
    }

    private String escape(String value) {
        return URLEncoder.encode(Objects.requireNonNull(value, "Callback value must not be null"),
                UTF_8);
    }

    private String unescape(String value) {
        return URLDecoder.decode(value, UTF_8);
    }
}
