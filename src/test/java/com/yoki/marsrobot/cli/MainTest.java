package com.yoki.marsrobot.cli;

import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MainTest {

    private record Result(int exitCode, List<String> out, String err) {
    }

    private static Result run(String stdin, String... args) {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        ByteArrayOutputStream err = new ByteArrayOutputStream();
        Main main = new Main(
                new ByteArrayInputStream(stdin.getBytes(StandardCharsets.UTF_8)),
                new PrintStream(out, true, StandardCharsets.UTF_8),
                new PrintStream(err, true, StandardCharsets.UTF_8));

        int exitCode = main.run(args);

        return new Result(exitCode, out.toString(StandardCharsets.UTF_8).lines().toList(),
                err.toString(StandardCharsets.UTF_8));
    }

    /** Stderr lines after the stdin hint. */
    private static List<String> errAfterHint(Result result) {
        assertTrue(result.err().startsWith(Main.STDIN_HINT), "missing stdin hint: " + result.err());
        return result.err().substring(Main.STDIN_HINT.length()).lines().filter(line -> !line.isEmpty()).toList();
    }

    @Nested
    class StandardInput {

        @Test
        void printsEachReport() {
            Result result = run("""
                    PLACE 0,0,NORTH
                    MOVE
                    REPORT
                    RIGHT
                    REPORT
                    """);

            assertEquals(Main.EXIT_OK, result.exitCode());
            assertEquals(List.of("0,1,NORTH", "0,1,EAST"), result.out());
        }

        @Test
        void printsHintOnStandardErrorOnly() {
            Result result = run("PLACE 0,0,NORTH\nREPORT\n");

            assertEquals(List.of("0,0,NORTH"), result.out());
            assertEquals(List.of(), errAfterHint(result));
            assertTrue(Main.STDIN_HINT.contains("Only REPORT prints a result"));
            assertTrue(Main.STDIN_HINT.contains("--verbose"));
        }

        @ParameterizedTest
        @ValueSource(strings = {"EXIT", "QUIT", "exit", "  Quit  ", "EXIT  # done"})
        void stopsReadingAtExitCommand(String exit) {
            Result result = run("PLACE 0,0,NORTH\nREPORT\n" + exit + "\nMOVE\nREPORT\n", "--verbose");

            assertEquals(Main.EXIT_OK, result.exitCode());
            assertEquals(List.of("0,0,NORTH"), result.out());
            assertEquals(List.of(), errAfterHint(result), "EXIT is not reported as an invalid command");
        }

        @Test
        void staysQuietAboutIgnoredCommandsByDefault() {
            Result result = run("MOVE\nPLACE 0,0,SOUTH\nMOVE\nREPORT\n");

            assertEquals(List.of("0,0,SOUTH"), result.out());
            assertEquals(List.of(), errAfterHint(result));
        }
    }

    @Nested
    class Verbose {

        @ParameterizedTest
        @ValueSource(strings = {"--verbose", "-v"})
        void explainsIgnoredCommandsWithLineNumbersOnStandardError(String flag) {
            Result result = run("""
                    MOVE
                    # comment is not reported
                    PLACE 0,0,SOUTH
                    MOVE
                    JUMP
                    REPORT
                    """, flag);

            assertEquals(List.of("0,0,SOUTH"), result.out());
            assertEquals(List.of(
                            "line 1: MOVE ignored: robot is not on the table yet",
                            "line 4: MOVE ignored: robot would fall off the table",
                            "line 5: invalid command ignored: unknown command 'JUMP' "
                                    + "(expected PLACE, MOVE, LEFT, RIGHT or REPORT)"),
                    errAfterHint(result));
        }
    }

    @Nested
    class Size {

        @ParameterizedTest
        @ValueSource(strings = {"--size", "-s"})
        void usesCustomTableSize(String flag) {
            Result result = run("PLACE 3,3,NORTH\nPLACE 2,2,NORTH\nMOVE\nREPORT\n", flag, "3x3");

            assertEquals(Main.EXIT_OK, result.exitCode());
            assertEquals(List.of("2,2,NORTH"), result.out());
        }

        @Test
        void supportsNonSquareTables() {
            Result result = run("PLACE 0,0,EAST\nMOVE\nMOVE\nREPORT\nLEFT\nMOVE\nREPORT\n", "--size", "2X1");

            assertEquals(List.of("1,0,EAST", "1,0,NORTH"), result.out());
        }

        @ParameterizedTest
        @ValueSource(strings = {"3", "3x", "x3", "0x3", "3x0", "3x-1", "axb", "3x3x3", "99999999999x3"})
        void rejectsInvalidSize(String size) {
            Result result = run("", "--size", size);

            assertEquals(Main.EXIT_USAGE, result.exitCode());
            assertTrue(result.err().contains("--size needs WIDTHxHEIGHT"));
        }

        @Test
        void rejectsMissingSize() {
            Result result = run("", "--size");

            assertEquals(Main.EXIT_USAGE, result.exitCode());
            assertTrue(result.err().contains("--size needs WIDTHxHEIGHT"));
        }
    }

    @Nested
    class FileInput {

        @TempDir
        Path dir;

        @Test
        void readsCommandsFromFile() throws IOException {
            Path input = Files.writeString(dir.resolve("input.txt"), "PLACE 1,2,EAST\nMOVE\nMOVE\nLEFT\nMOVE\nREPORT\n");

            Result result = run("ignored stdin", input.toString());

            assertEquals(Main.EXIT_OK, result.exitCode());
            assertEquals(List.of("3,3,NORTH"), result.out());
            assertEquals("", result.err(), "no stdin hint when reading a file");
        }

        @Test
        void acceptsVerboseFlagAfterFile() throws IOException {
            Path input = Files.writeString(dir.resolve("input.txt"), "REPORT\n");

            Result result = run("", input.toString(), "--verbose");

            assertEquals(Main.EXIT_OK, result.exitCode());
            assertTrue(result.err().contains("line 1: REPORT ignored"));
        }

        @Test
        void failsWhenFileDoesNotExist() {
            Result result = run("", dir.resolve("missing.txt").toString());

            assertEquals(Main.EXIT_IO_ERROR, result.exitCode());
            assertTrue(result.err().contains("file not found"));
        }

        @Test
        void failsWhenPathIsADirectory() {
            Result result = run("", dir.toString());

            assertEquals(Main.EXIT_IO_ERROR, result.exitCode());
            assertTrue(result.err().startsWith("error:"));
        }
    }

    @Nested
    class Arguments {

        @ParameterizedTest
        @ValueSource(strings = {"--help", "-h"})
        void printsUsageAndSucceeds(String flag) {
            Result result = run("", flag);

            assertEquals(Main.EXIT_OK, result.exitCode());
            assertTrue(result.out().get(0).startsWith("Usage:"));
        }

        @Test
        void rejectsUnknownOption() {
            Result result = run("", "--fast");

            assertEquals(Main.EXIT_USAGE, result.exitCode());
            assertTrue(result.err().contains("unexpected argument '--fast'"));
            assertTrue(result.err().contains("Usage:"));
        }

        @Test
        void rejectsMoreThanOneFile() {
            Result result = run("", "a.txt", "b.txt");

            assertEquals(Main.EXIT_USAGE, result.exitCode());
            assertTrue(result.err().contains("unexpected argument 'b.txt'"));
        }
    }
}
