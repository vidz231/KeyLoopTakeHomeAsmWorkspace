package com.keyloop.leads.architecture;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.Test;

class PackageBoundaryTest {

    @Test
    void shouldKeepApplicationLayerIndependentWhenCheckingImports() throws IOException {
        Path applicationRoot = Path.of("src/main/java/com/keyloop/leads/lead/application");

        List<String> violations = Files.walk(applicationRoot)
            .filter(path -> path.toString().endsWith(".java"))
            .flatMap(path -> importsFrom(path).stream())
            .filter(line -> line.contains("com.keyloop.leads.lead.api.") || line.contains("com.keyloop.leads.lead.infrastructure."))
            .toList();

        assertThat(violations).isEmpty();
    }

    private List<String> importsFrom(Path path) {
        try {
            return Files.readAllLines(path).stream()
                .filter(line -> line.startsWith("import "))
                .map(line -> path + ": " + line)
                .toList();
        } catch (IOException exception) {
            throw new IllegalStateException("Failed to read " + path, exception);
        }
    }
}
