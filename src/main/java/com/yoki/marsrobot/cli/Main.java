package com.yoki.marsrobot.cli;

import com.yoki.marsrobot.command.Outcome;
import com.yoki.marsrobot.domain.Table;
import com.yoki.marsrobot.simulation.Simulator;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Command-line entry point: reads commands from a file or standard input and prints each REPORT
 * to standard output as soon as it is executed.
 */
public final class Main {

    static final int EXIT_OK = 0;
    static final int EXIT_IO_ERROR = 1;
    static final int EXIT_USAGE = 2;

    private static final String USAGE = """
            Usage: java -jar mars-robot-<version>.jar [--verbose] [--size WxH] [FILE]

            Reads robot commands from FILE, or from standard input if no FILE is given,
            and prints the result of each REPORT to standard output.

            Commands: PLACE X,Y,F | MOVE | LEFT | RIGHT | REPORT   (F = NORTH, EAST, SOUTH or WEST)
            Blank lines and anything after # are skipped. EXIT or QUIT stops reading input.

            Options:
              -v, --verbose    explain ignored commands on standard error
              -s, --size WxH   table width and height, e.g. 3x3 (default 5x5)
              -h, --help       show this help
            """;

    /** Printed to stderr when reading stdin, so stdout stays REPORT-only even when piped. */
    static final String STDIN_HINT = """
            Reading commands from standard input, one per line. Only REPORT prints a result;
            add --verbose to see why a command is ignored. Type EXIT to finish.""";

    private static final Pattern SIZE = Pattern.compile("(\\d+)[xX](\\d+)");

    private final InputStream in;
    private final PrintStream out;
    private final PrintStream err;

    Main(InputStream in, PrintStream out, PrintStream err) {
        this.in = in;
        this.out = out;
        this.err = err;
    }

    public static void main(String[] args) {
        System.exit(new Main(System.in, System.out, System.err).run(args));
    }

    /** Runs the simulator with the given arguments and returns the process exit code. */
    int run(String... args) {
        boolean verbose = false;
        Table table = Table.standard();
        String file = null;

        for (int i = 0; i < args.length; i++) {
            String arg = args[i];
            switch (arg) {
                case "-h", "--help" -> {
                    out.print(USAGE);
                    return EXIT_OK;
                }
                case "-v", "--verbose" -> verbose = true;
                case "-s", "--size" -> {
                    Optional<Table> size = i + 1 < args.length ? parseSize(args[++i]) : Optional.empty();
                    if (size.isEmpty()) {
                        return usageError(arg + " needs WIDTHxHEIGHT with positive numbers, e.g. 3x3");
                    }
                    table = size.get();
                }
                default -> {
                    if (arg.startsWith("-") || file != null) {
                        return usageError("unexpected argument '" + arg + "'");
                    }
                    file = arg;
                }
            }
        }

        if (file == null) {
            err.println(STDIN_HINT);
            return simulate(new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8)), table, verbose);
        }

        try (BufferedReader reader = Files.newBufferedReader(Path.of(file), StandardCharsets.UTF_8)) {
            return simulate(reader, table, verbose);
        } catch (NoSuchFileException e) {
            err.println("error: file not found: " + file);
            return EXIT_IO_ERROR;
        } catch (IOException e) {
            err.println("error: cannot read " + file + ": " + e.getMessage());
            return EXIT_IO_ERROR;
        }
    }

    private int usageError(String message) {
        err.println("error: " + message);
        err.print(USAGE);
        return EXIT_USAGE;
    }

    /** Parses {@code WxH}, e.g. {@code 3x3}; empty if malformed or not positive. */
    private static Optional<Table> parseSize(String value) {
        Matcher match = SIZE.matcher(value);
        if (!match.matches()) {
            return Optional.empty();
        }
        try {
            int width = Integer.parseInt(match.group(1));
            int height = Integer.parseInt(match.group(2));
            return width > 0 && height > 0 ? Optional.of(new Table(width, height)) : Optional.empty();
        } catch (NumberFormatException e) {
            // Too large for an int.
            return Optional.empty();
        }
    }

    private int simulate(BufferedReader reader, Table table, boolean verbose) {
        Simulator simulator = new Simulator(table);
        int lineNumber = 0;
        try {
            String line;
            while ((line = reader.readLine()) != null) {
                lineNumber++;
                if (isExit(line)) {
                    break;
                }
                Optional<Outcome> outcome = simulator.execute(line);
                if (outcome.isPresent()) {
                    print(outcome.get(), lineNumber, verbose);
                }
            }
        } catch (IOException e) {
            err.println("error: failed reading input at line " + (lineNumber + 1) + ": " + e.getMessage());
            return EXIT_IO_ERROR;
        }
        return EXIT_OK;
    }

    /**
     * EXIT and QUIT end the session the same way on every platform. They control the CLI, not the
     * robot, so they are handled here rather than in the command parser.
     */
    private static boolean isExit(String line) {
        String command = line.split("#", 2)[0].strip();
        return command.equalsIgnoreCase("EXIT") || command.equalsIgnoreCase("QUIT");
    }

    private void print(Outcome outcome, int lineNumber, boolean verbose) {
        switch (outcome) {
            case Outcome.Reported reported -> {
                out.println(reported.report());
                out.flush();
            }
            case Outcome.Ignored ignored -> {
                if (verbose) {
                    err.println("line " + lineNumber + ": " + ignored.reason());
                }
            }
            case Outcome.Updated updated -> {
                // State changes are silent; only REPORT produces output.
            }
        }
    }
}
