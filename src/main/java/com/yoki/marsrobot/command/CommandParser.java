package com.yoki.marsrobot.command;

import com.yoki.marsrobot.domain.Direction;
import com.yoki.marsrobot.domain.Position;

import java.util.Arrays;
import java.util.Locale;
import java.util.Optional;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

/**
 * Turns one line of input into a {@link Command}, or explains why it cannot.
 * <p>
 * Keywords and directions are case-insensitive, surrounding whitespace is ignored and spaces
 * are allowed around the commas in {@code PLACE X,Y,F}. Whether a PLACE is actually on the
 * table is decided when it executes, not here.
 */
public class CommandParser {

    private static final String KEYWORDS = "PLACE, MOVE, LEFT, RIGHT or REPORT";
    private static final String PLACE_FORMAT = "PLACE expects X,Y,F, e.g. PLACE 1,2,NORTH";
    private static final String DIRECTIONS = Arrays.stream(Direction.values())
            .map(Direction::name)
            .collect(Collectors.joining(", "));
    // ASCII digits only; \d does not match other scripts' digits without UNICODE_CHARACTER_CLASS.
    private static final Pattern INTEGER = Pattern.compile("-?\\d+");
    private static final int MAX_ECHO_LENGTH = 20;

    /** Parses one line. Never throws. */
    public ParseResult parse(String line) {
        if (line == null || line.isBlank()) {
            return new ParseResult.Invalid("empty line");
        }
        String[] parts = line.strip().split("\\s+", 2);
        String keyword = parts[0].toUpperCase(Locale.ROOT);
        String argument = parts.length > 1 ? parts[1] : "";

        return switch (keyword) {
            case "PLACE" -> parsePlace(argument);
            case "MOVE" -> withoutArgument(keyword, argument, new MoveCommand());
            case "LEFT" -> withoutArgument(keyword, argument, new LeftCommand());
            case "RIGHT" -> withoutArgument(keyword, argument, new RightCommand());
            case "REPORT" -> withoutArgument(keyword, argument, new ReportCommand());
            default -> new ParseResult.Invalid(
                    "unknown command " + quote(parts[0]) + " (expected " + KEYWORDS + ")");
        };
    }

    private static ParseResult withoutArgument(String keyword, String argument, Command command) {
        return argument.isEmpty()
                ? new ParseResult.Parsed(command)
                : new ParseResult.Invalid(keyword + " takes no arguments");
    }

    private static ParseResult parsePlace(String argument) {
        String[] fields = argument.split(",", -1);
        if (fields.length != 3) {
            return new ParseResult.Invalid(PLACE_FORMAT);
        }
        String rawX = fields[0].strip();
        String rawY = fields[1].strip();
        String rawFacing = fields[2].strip();

        if (!INTEGER.matcher(rawX).matches() || !INTEGER.matcher(rawY).matches()) {
            return new ParseResult.Invalid(
                    "PLACE needs whole-number coordinates, got " + quote(rawX) + "," + quote(rawY));
        }
        int x;
        int y;
        try {
            x = Integer.parseInt(rawX);
            y = Integer.parseInt(rawY);
        } catch (NumberFormatException e) {
            return new ParseResult.Invalid("PLACE coordinates are out of range");
        }

        Optional<Direction> facing = Arrays.stream(Direction.values())
                .filter(direction -> direction.name().equalsIgnoreCase(rawFacing))
                .findFirst();
        if (facing.isEmpty()) {
            return new ParseResult.Invalid(quote(rawFacing) + " is not a direction (" + DIRECTIONS + ")");
        }
        return new ParseResult.Parsed(new PlaceCommand(new Position(x, y), facing.get()));
    }

    /** Quotes user input for a message, shortened so a huge line cannot flood the output. */
    private static String quote(String text) {
        String shown = text.length() <= MAX_ECHO_LENGTH ? text : text.substring(0, MAX_ECHO_LENGTH - 1) + "…";
        return "'" + shown + "'";
    }
}
