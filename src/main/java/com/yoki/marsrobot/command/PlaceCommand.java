package com.yoki.marsrobot.command;

import com.yoki.marsrobot.domain.Direction;
import com.yoki.marsrobot.domain.Position;
import com.yoki.marsrobot.domain.Robot;
import com.yoki.marsrobot.domain.Table;

import java.util.Objects;
import java.util.Optional;

/**
 * Puts the robot on the table, replacing any previous placement. A placement off the table is
 * ignored and leaves the current robot (if any) where it was.
 */
public record PlaceCommand(Position position, Direction facing) implements Command {

    public PlaceCommand {
        Objects.requireNonNull(position, "position");
        Objects.requireNonNull(facing, "facing");
    }

    @Override
    public Outcome execute(Optional<Robot> robot, Table table) {
        if (!table.contains(position)) {
            return new Outcome.Ignored(
                    "PLACE ignored: " + position.x() + "," + position.y() + " is off the table");
        }
        return new Outcome.Updated(new Robot(position, facing));
    }
}
