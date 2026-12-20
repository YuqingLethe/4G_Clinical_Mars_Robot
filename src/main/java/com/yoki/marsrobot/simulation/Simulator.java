package com.yoki.marsrobot.simulation;

import com.yoki.marsrobot.command.CommandParser;
import com.yoki.marsrobot.command.Outcome;
import com.yoki.marsrobot.command.ParseResult;
import com.yoki.marsrobot.domain.Robot;
import com.yoki.marsrobot.domain.Table;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * Runs input lines against one robot on one table, one line at a time.
 * <p>
 * Feeding lines one by one lets callers react to each result immediately (e.g. print a REPORT
 * as soon as it is typed). Not thread-safe: use one instance per session.
 */
public class Simulator {

    private final Table table;
    private final CommandParser parser;
    private Robot robot;

    public Simulator() {
        this(Table.standard());
    }

    public Simulator(Table table) {
        this(table, new CommandParser());
    }

    public Simulator(Table table, CommandParser parser) {
        this.table = Objects.requireNonNull(table, "table");
        this.parser = Objects.requireNonNull(parser, "parser");
    }

    /**
     * Executes one line of input.
     *
     * Anything after {@code #} is a comment, so {@code MOVE  # north edge} runs MOVE.
     *
     * @return the outcome, or empty if the line is blank or only a comment
     */
    public Optional<Outcome> execute(String line) {
        String text = withoutComment(line);
        if (text.isEmpty()) {
            return Optional.empty();
        }
        Outcome outcome = switch (parser.parse(text)) {
            case ParseResult.Parsed parsed -> parsed.command().execute(robot(), table);
            case ParseResult.Invalid invalid -> new Outcome.Ignored("invalid command ignored: " + invalid.reason());
        };

        if (outcome instanceof Outcome.Updated updated) {
            robot = updated.robot();
        }
        return Optional.of(outcome);
    }

    /** Executes all lines in order and returns the REPORT output. */
    public List<String> run(List<String> lines) {
        List<String> reports = new ArrayList<>();
        for (String line : lines) {
            execute(line).ifPresent(outcome -> {
                if (outcome instanceof Outcome.Reported reported) {
                    reports.add(reported.report());
                }
            });
        }
        return reports;
    }

    private static String withoutComment(String line) {
        if (line == null) {
            return "";
        }
        int hash = line.indexOf('#');
        return (hash >= 0 ? line.substring(0, hash) : line).strip();
    }

    /** The robot currently on the table, or empty if no valid PLACE has happened yet. */
    public Optional<Robot> robot() {
        return Optional.ofNullable(robot);
    }

    public Table table() {
        return table;
    }
}
