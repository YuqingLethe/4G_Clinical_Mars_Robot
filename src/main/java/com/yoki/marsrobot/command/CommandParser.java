package com.yoki.marsrobot.command;

import com.yoki.marsrobot.domain.Direction;
import com.yoki.marsrobot.domain.Position;

import java.util.Arrays;
import java.util.Locale;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

/**
 * Turns one line of input into a {@link Command}.
 * <p>
 * Keywords and directions are case-insensitive, surrounding whitespace is ignored and spaces
 * are allowed around the commas in {@code PLACE X,Y,F}. Anything else is not a command.
 * Whether a PLACE is actually on the table is decided when it executes, not here.
 */
public class CommandParser {

    private static final Pattern PLACE = Pattern.compile(
            "PLACE\\s+(-?\\d+)\\s*,\\s*(-?\\d+)\\s*,\\s*(" + directionNames() + ")",
            Pattern.CASE_INSENSITIVE);

    /** Returns the command on this line, or empty if the line is not a valid command. Never throws. */
    public Optional<Command> parse(String line) {
        if (line == null) {
            return Optional.empty();
        }
        String trimmed = line.strip();

        Matcher place = PLACE.matcher(trimmed);
        if (place.matches()) {
            return parsePlace(place);
        }
        return switch (trimmed.toUpperCase(Locale.ROOT)) {
            case "MOVE" -> Optional.of(new MoveCommand());
            case "LEFT" -> Optional.of(new LeftCommand());
            case "RIGHT" -> Optional.of(new RightCommand());
            case "REPORT" -> Optional.of(new ReportCommand());
            default -> Optional.empty();
        };
    }

    private static Optional<Command> parsePlace(Matcher place) {
        try {
            int x = Integer.parseInt(place.group(1));
            int y = Integer.parseInt(place.group(2));
            Direction facing = Direction.valueOf(place.group(3).toUpperCase(Locale.ROOT));
            return Optional.of(new PlaceCommand(new Position(x, y), facing));
        } catch (NumberFormatException e) {
            // Coordinates too large for an int can never be on the table.
            return Optional.empty();
        }
    }

    private static String directionNames() {
        return Arrays.stream(Direction.values())
                .map(Direction::name)
                .collect(Collectors.joining("|"));
    }
}
