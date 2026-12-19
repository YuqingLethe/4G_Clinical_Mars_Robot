package com.yoki.marsrobot.command;

import com.yoki.marsrobot.domain.Robot;
import com.yoki.marsrobot.domain.Table;

import java.util.Optional;

/**
 * A single, already-parsed instruction for the robot.
 */
public sealed interface Command permits PlaceCommand, RobotCommand {

    /**
     * @param robot the robot currently on the table, or empty if no valid PLACE has happened yet
     * @param table the table the robot must not fall off
     */
    Outcome execute(Optional<Robot> robot, Table table);
}
