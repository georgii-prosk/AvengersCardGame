package com.avengers.cardgame.dfa;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Структурный тест: пакет dfa не должен зависеть от других пакетов проекта.
 */
class DfaIndependenceTest {

    private final Path dfaSources = Path.of("src/main/java/com/avengers/cardgame/dfa");

    @Test
    @DisplayName("dfa импортирует только JDK")
    void dependsOnlyOnJdk() throws IOException {
        try (Stream<Path> files = Files.walk(dfaSources)) {
            List<String> violations = files
                    .filter(path -> path.toString().endsWith(".java"))
                    .flatMap(this::imports)
                    .filter(line -> !line.startsWith("import java."))
                    .toList();

            assertTrue(violations.isEmpty(),
                    "Пакет dfa не должен зависеть от проекта, нарушения: " + violations);
        }
    }

    private Stream<String> imports(Path file) {
        try {
            return Files.readAllLines(file).stream()
                    .map(String::trim)
                    .filter(line -> line.startsWith("import "));
        } catch (IOException exception) {
            throw new IllegalStateException("Cannot read " + file, exception);
        }
    }
}
