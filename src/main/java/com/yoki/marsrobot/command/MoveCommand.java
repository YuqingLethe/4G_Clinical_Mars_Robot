package com.yoki.marsrobot.command;

import com.yoki.marsrobot.domain.Robot;
import com.yoki.marsrobot.domain.Table;

/**
 * Moves the robot one unit forward, unless that would make it fall off the table.
 */
public record MoveCommand() implements RobotCommand {

    @Override
    public String name() {
        return "MOVE";
    }

    @Override
    public Outcome applyTo(Robot robot, Table table) {
        Robot moved = robot.moveForward();
        if (!table.contains(moved.position())) {
            return new Outcome.Ignored("MOVE ignored: robot would fall off the table");
        }
        return new Outcome.Updated(moved);
    }
}
