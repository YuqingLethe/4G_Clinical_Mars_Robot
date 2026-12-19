package com.yoki.marsrobot.cli;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

/**
 * Runs every {@code samples/*.txt} through the CLI and compares stdout with the matching
 * {@code *.expected} file, so the sample data shipped with the project is always correct.
 * An optional {@code *.args} file holds extra CLI options, e.g. {@code --size 3x3}.
 */
class SamplesTest {

    private static final Path SAMPLES = Path.of("samples");

    static Stream<String> samples() throws IOException {
        try (Stream<Path> files = Files.list(SAMPLES)) {
            return files.map(file -> file.getFileName().toString())
                    .filter(name -> name.endsWith(".txt"))
                    .sorted()
                    .toList()
                    .stream();
        }
    }

    @Test
    void samplesExist() throws IOException {
        assertFalse(samples().toList().isEmpty(), "no samples found in " + SAMPLES.toAbsolutePath());
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("samples")
    void producesExpectedOutput(String sample) throws IOException {
        String name = sample.replaceFirst("\\.txt$", "");
        Path expected = SAMPLES.resolve(name + ".expected");

        ByteArrayOutputStream out = new ByteArrayOutputStream();
        ByteArrayOutputStream err = new ByteArrayOutputStream();
        int exitCode = new Main(
                new ByteArrayInputStream(new byte[0]),
                new PrintStream(out, true, StandardCharsets.UTF_8),
                new PrintStream(err, true, StandardCharsets.UTF_8),
                false).run(argsFor(name).toArray(String[]::new));

        assertEquals(Main.EXIT_OK, exitCode, err.toString(StandardCharsets.UTF_8));
        assertEquals(Files.readAllLines(expected), out.toString(StandardCharsets.UTF_8).lines().toList());
    }

    /** CLI arguments for a sample: options from an optional {@code name.args} file, then the input file. */
    private static List<String> argsFor(String name) throws IOException {
        List<String> args = new ArrayList<>();
        Path argsFile = SAMPLES.resolve(name + ".args");
        if (Files.exists(argsFile)) {
            String options = Files.readString(argsFile).strip();
            if (!options.isEmpty()) {
                args.addAll(List.of(options.split("\\s+")));
            }
        }
        args.add(SAMPLES.resolve(name + ".txt").toString());
        return args;
    }
}
