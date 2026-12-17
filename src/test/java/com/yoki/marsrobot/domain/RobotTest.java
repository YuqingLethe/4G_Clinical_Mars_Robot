package com.yoki.marsrobot.domain;

import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class RobotTest {

    @Nested
    class Constructor {

        @Test
        void rejectsMissingPosition() {
            assertThrows(NullPointerException.class, () -> new Robot(null, Direction.NORTH));
        }

        @Test
        void rejectsMissingFacing() {
            assertThrows(NullPointerException.class, () -> new Robot(new Position(0, 0), null));
        }
    }

    @Nested
    class MoveForward {

        @ParameterizedTest
        @CsvSource({"NORTH, 1, 2", "EAST, 2, 1", "SOUTH, 1, 0", "WEST, 0, 1"})
        void stepsInFacingDirection(Direction facing, int expectedX, int expectedY) {
            Robot moved = new Robot(new Position(1, 1), facing).moveForward();

            assertEquals(new Robot(new Position(expectedX, expectedY), facing), moved);
        }

        @Test
        void doesNotMutateOriginal() {
            Robot robot = new Robot(new Position(0, 0), Direction.NORTH);

            robot.moveForward();

            assertEquals(new Robot(new Position(0, 0), Direction.NORTH), robot);
        }
    }

    @Nested
    class TurnLeft {

        @Test
        void changesFacingButNotPosition() {
            Robot robot = new Robot(new Position(3, 2), Direction.NORTH);

            assertEquals(new Robot(new Position(3, 2), Direction.WEST), robot.turnLeft());
        }

        @Test
        void doesNotMutateOriginal() {
            Robot robot = new Robot(new Position(3, 2), Direction.NORTH);

            robot.turnLeft();

            assertEquals(new Robot(new Position(3, 2), Direction.NORTH), robot);
        }
    }

    @Nested
    class TurnRight {

        @Test
        void changesFacingButNotPosition() {
            Robot robot = new Robot(new Position(3, 2), Direction.NORTH);

            assertEquals(new Robot(new Position(3, 2), Direction.EAST), robot.turnRight());
        }

        @Test
        void doesNotMutateOriginal() {
            Robot robot = new Robot(new Position(3, 2), Direction.NORTH);

            robot.turnRight();

            assertEquals(new Robot(new Position(3, 2), Direction.NORTH), robot);
        }
    }

    @Nested
    class Report {

        @Test
        void usesXYFFormat() {
            assertEquals("3,3,NORTH", new Robot(new Position(3, 3), Direction.NORTH).report());
        }
    }
}
