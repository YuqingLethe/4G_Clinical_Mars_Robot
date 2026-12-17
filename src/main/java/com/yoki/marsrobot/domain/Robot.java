package com.yoki.marsrobot.domain;

import java.util.Objects;

/**
 * Immutable snapshot of a robot placed on the table. Every action returns a new {@code Robot}.
 * <p>
 * The robot knows nothing about table bounds; callers check the result against a {@link Table}
 * and keep the previous robot when a move would make it fall.
 */
public record Robot(Position position, Direction facing) {

    public Robot {
        Objects.requireNonNull(position, "position");
        Objects.requireNonNull(facing, "facing");
    }

    /** The robot one unit forward in the direction it is facing (bounds not checked). */
    public Robot moveForward() {
        return new Robot(position.translate(facing), facing);
    }

    public Robot turnLeft() {
        return new Robot(position, facing.left());
    }

    public Robot turnRight() {
        return new Robot(position, facing.right());
    }

    /** Report in the form {@code X,Y,F}, e.g. {@code 0,1,NORTH}. */
    public String report() {
        return position.x() + "," + position.y() + "," + facing;
    }
}
