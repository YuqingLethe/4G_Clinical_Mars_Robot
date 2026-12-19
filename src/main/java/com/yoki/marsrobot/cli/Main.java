package com.yoki.marsrobot.cli;

import com.yoki.marsrobot.command.Outcome;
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

/**
 * Command-line entry point: reads commands from a file or standard input and prints each REPORT
 * to standard output as soon as it is executed.
 */
public final class Main {

    static final int EXIT_OK = 0;
    static final int EXIT_IO_ERROR = 1;
    static final int EXIT_USAGE = 2;

    private static final String USAGE = """
            Usage: java -jar mars-robot.jar [--verbose] [FILE]

            Reads robot commands from FILE, or from standard input if no FILE is given,
            and prints the result of each REPORT to standard output.

            Commands: PLACE X,Y,F | MOVE | LEFT | RIGHT | REPORT   (F = NORTH, EAST, SOUTH or WEST)
            Blank lines and lines starting with # are skipped.

            Options:
              -v, --verbose   explain ignored commands on standard error
              -h, --help      show this help
            """;

    private final InputStream in;
    private final PrintStream out;
    private final PrintStream err;
    private final boolean interactive;

    Main(InputStream in, PrintStream out, PrintStream err, boolean interactive) {
        this.in = in;
        this.out = out;
        this.err = err;
        this.interactive = interactive;
    }

    public static void main(String[] args) {
        boolean interactive = System.console() != null;
        System.exit(new Main(System.in, System.out, System.err, interactive).run(args));
    }

    /** Runs the simulator with the given arguments and returns the process exit code. */
    int run(String... args) {
        boolean verbose = false;
        String file = null;

        for (String arg : args) {
            switch (arg) {
                case "-h", "--help" -> {
                    out.print(USAGE);
                    return EXIT_OK;
                }
                case "-v", "--verbose" -> verbose = true;
                default -> {
                    if (arg.startsWith("-") || file != null) {
                        err.println("error: unexpected argument '" + arg + "'");
                        err.print(USAGE);
                        return EXIT_USAGE;
                    }
                    file = arg;
                }
            }
        }

        if (file == null) {
            if (interactive) {
                err.println("Enter commands, one per line (Ctrl-D to finish). Try: PLACE 0,0,NORTH");
            }
            return simulate(new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8)), verbose);
        }

        try (BufferedReader reader = Files.newBufferedReader(Path.of(file), StandardCharsets.UTF_8)) {
            return simulate(reader, verbose);
        } catch (NoSuchFileException e) {
            err.println("error: file not found: " + file);
            return EXIT_IO_ERROR;
        } catch (IOException e) {
            err.println("error: cannot read " + file + ": " + e.getMessage());
            return EXIT_IO_ERROR;
        }
    }

    private int simulate(BufferedReader reader, boolean verbose) {
        Simulator simulator = new Simulator();
        int lineNumber = 0;
        try {
            String line;
            while ((line = reader.readLine()) != null) {
                lineNumber++;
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
