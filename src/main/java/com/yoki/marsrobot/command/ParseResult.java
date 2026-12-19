package com.yoki.marsrobot.command;

import java.util.Objects;

/**
 * Result of parsing one line: either a command, or the reason the line is not one.
 */
public sealed interface ParseResult {

    record Parsed(Command command) implements ParseResult {
        public Parsed {
            Objects.requireNonNull(command, "command");
        }
    }

    /** {@code reason} is user-facing, e.g. {@code 'UP' is not a direction (NORTH, EAST, SOUTH, WEST)}. */
    record Invalid(String reason) implements ParseResult {
        public Invalid {
            Objects.requireNonNull(reason, "reason");
        }
    }
}
