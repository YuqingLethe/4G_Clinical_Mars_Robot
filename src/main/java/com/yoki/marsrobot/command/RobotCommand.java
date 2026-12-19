package com.yoki.marsrobot.command;

import com.yoki.marsrobot.domain.Robot;
import com.yoki.marsrobot.domain.Table;

import java.util.Optional;

/**
 * A command that acts on a robot already on the table. Until the first valid PLACE, these
 * commands are discarded, so implementations only handle the placed case.
 */
public sealed interface RobotCommand extends Command
        permits MoveCommand, LeftCommand, RightCommand, ReportCommand {

    /** Keyword used in input and in messages, e.g. {@code MOVE}. */
    String name();

    Outcome applyTo(Robot robot, Table table);

    @Override
    default Outcome execute(Optional<Robot> robot, Table table) {
        return robot.map(placed -> applyTo(placed, table))
                .orElseGet(() -> new Outcome.Ignored(name() + " ignored: robot is not on the table yet"));
    }
}
