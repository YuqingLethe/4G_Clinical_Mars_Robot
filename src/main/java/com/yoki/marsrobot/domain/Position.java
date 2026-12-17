package com.yoki.marsrobot.domain;

import java.util.Objects;

/**
 * A point on the table grid. The origin (0,0) is the south-west corner.
 */
public record Position(int x, int y) {

    /** The adjacent position one unit away in the given direction. */
    public Position translate(Direction direction) {
        Objects.requireNonNull(direction, "direction");
        return new Position(x + direction.dx(), y + direction.dy());
    }
}
