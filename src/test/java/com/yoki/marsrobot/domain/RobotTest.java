package com.yoki.marsrobot.domain;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class RobotTest {

    @ParameterizedTest
    @CsvSource({"NORTH, 1, 2", "EAST, 2, 1", "SOUTH, 1, 0", "WEST, 0, 1"})
    void moveForwardStepsInFacingDirection(Direction facing, int expectedX, int expectedY) {
        Robot moved = new Robot(new Position(1, 1), facing).moveForward();

        assertEquals(new Robot(new Position(expectedX, expectedY), facing), moved);
    }

    @Test
    void turningChangesFacingButNotPosition() {
        Robot robot = new Robot(new Position(3, 2), Direction.NORTH);

        assertEquals(new Robot(new Position(3, 2), Direction.WEST), robot.turnLeft());
        assertEquals(new Robot(new Position(3, 2), Direction.EAST), robot.turnRight());
    }

    @Test
    void actionsDoNotMutateTheOriginalRobot() {
        Robot robot = new Robot(new Position(0, 0), Direction.NORTH);

        robot.moveForward();
        robot.turnLeft();

        assertEquals(new Robot(new Position(0, 0), Direction.NORTH), robot);
    }

    @Test
    void reportUsesXYFFormat() {
        assertEquals("3,3,NORTH", new Robot(new Position(3, 3), Direction.NORTH).report());
    }

    @Test
    void rejectsMissingPositionOrFacing() {
        assertThrows(NullPointerException.class, () -> new Robot(null, Direction.NORTH));
        assertThrows(NullPointerException.class, () -> new Robot(new Position(0, 0), null));
    }
}
