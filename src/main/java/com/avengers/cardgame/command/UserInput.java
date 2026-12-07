package com.avengers.cardgame.command;

import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Optional;

/**
 * Входящий ввод пользователя: текст сообщения или callback-данные.
 *
 * @param source   источник ввода
 * @param raw      исходная строка
 * @param callback разобранные callback-данные, если ввод пришёл из кнопки
 */
public record UserInput(
        Source source,
        String raw,
        Optional<CallbackData> callback
) {

    public enum Source {
        MESSAGE,
        CALLBACK
    }

    public UserInput {
        Objects.requireNonNull(source, "Source must not be null");
        Objects.requireNonNull(raw, "Raw input must not be null");
        Objects.requireNonNull(callback, "Callback must not be null");
    }

    public UserInput(Source source, String raw) {
        this(source, raw, Optional.empty());
    }

    /**
     * Возвращает первый токен текстового ввода в нижнем регистре.
     */
    public String firstToken() {
        String trimmed = raw.trim();
        if (trimmed.isEmpty()) {
            return "";
        }
        int space = trimmed.indexOf(' ');
        String token = space < 0 ? trimmed : trimmed.substring(0, space);
        return token.toLowerCase(Locale.ROOT);
    }

    /**
     * Возвращает аргументы текстового ввода без первого токена.
     */
    public List<String> arguments() {
        String trimmed = raw.trim();
        if (trimmed.isEmpty()) {
            return List.of();
        }
        int space = trimmed.indexOf(' ');
        if (space < 0) {
            return List.of();
        }
        String tail = trimmed.substring(space + 1).trim();
        return tail.isEmpty() ? List.of() : List.of(tail.split("\\s+"));
    }
}
