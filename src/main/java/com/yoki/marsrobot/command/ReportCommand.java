package com.yoki.marsrobot.command;

import com.yoki.marsrobot.domain.Robot;
import com.yoki.marsrobot.domain.Table;

/**
 * Announces the robot's position and facing as {@code X,Y,F}.
 */
public record ReportCommand() implements RobotCommand {

    @Override
    public String name() {
        return "REPORT";
    }

    @Override
    public Outcome applyTo(Robot robot, Table table) {
        return new Outcome.Reported(robot.report());
    }
}
