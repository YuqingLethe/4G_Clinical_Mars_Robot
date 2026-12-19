package com.yoki.marsrobot.command;

import com.yoki.marsrobot.domain.Robot;
import com.yoki.marsrobot.domain.Table;

/**
 * Rotates the robot 90 degrees clockwise in place.
 */
public record RightCommand() implements RobotCommand {

    @Override
    public String name() {
        return "RIGHT";
    }

    @Override
    public Outcome applyTo(Robot robot, Table table) {
        return new Outcome.Updated(robot.turnRight());
    }
}
