package com.yoki.marsrobot.domain;

import java.util.Objects;

/**
 * A rectangular, obstruction-free tabletop. Valid positions are
 * {@code 0 <= x < width} and {@code 0 <= y < height}.
 */
public record Table(int width, int height) {

    public static final int DEFAULT_SIZE = 5;

    public Table {
        if (width <= 0 || height <= 0) {
            throw new IllegalArgumentException(
                    "Table dimensions must be positive, got " + width + "x" + height);
        }
    }

    /** The 5x5 table described in the specification. */
    public static Table standard() {
        return new Table(DEFAULT_SIZE, DEFAULT_SIZE);
    }

    /** Whether the robot can stand on this position without falling off. */
    public boolean contains(Position position) {
        Objects.requireNonNull(position, "position");
        return position.x() >= 0 && position.x() < width
                && position.y() >= 0 && position.y() < height;
    }
}
