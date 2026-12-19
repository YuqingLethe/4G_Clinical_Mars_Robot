package com.yoki.marsrobot.command;

import com.yoki.marsrobot.domain.Direction;
import com.yoki.marsrobot.domain.Position;
import com.yoki.marsrobot.domain.Robot;
import com.yoki.marsrobot.domain.Table;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;

class CommandTest {

    private final Table table = Table.standard();

    private static Robot robotAt(int x, int y, Direction facing) {
        return new Robot(new Position(x, y), facing);
    }

    @Nested
    class Place {

        @Test
        void putsRobotOnTableWhenNotPlacedYet() {
            Outcome outcome = new PlaceCommand(new Position(1, 2), Direction.EAST)
                    .execute(Optional.empty(), table);

            assertEquals(new Outcome.Updated(robotAt(1, 2, Direction.EAST)), outcome);
        }

        @Test
        void replacesExistingRobot() {
            Outcome outcome = new PlaceCommand(new Position(4, 4), Direction.SOUTH)
                    .execute(Optional.of(robotAt(0, 0, Direction.NORTH)), table);

            assertEquals(new Outcome.Updated(robotAt(4, 4, Direction.SOUTH)), outcome);
        }

        @ParameterizedTest
        @CsvSource({"-1, 0", "0, -1", "5, 0", "0, 5"})
        void isIgnoredWhenOffTheTable(int x, int y) {
            Outcome outcome = new PlaceCommand(new Position(x, y), Direction.NORTH)
                    .execute(Optional.of(robotAt(2, 2, Direction.NORTH)), table);

            assertInstanceOf(Outcome.Ignored.class, outcome);
        }
    }

    @Nested
    class Move {

        @Test
        void movesOneUnitForward() {
            Outcome outcome = new MoveCommand().execute(Optional.of(robotAt(0, 0, Direction.NORTH)), table);

            assertEquals(new Outcome.Updated(robotAt(0, 1, Direction.NORTH)), outcome);
        }

        @ParameterizedTest
        @CsvSource({"2, 4, NORTH", "4, 2, EAST", "2, 0, SOUTH", "0, 2, WEST"})
        void isIgnoredWhenRobotWouldFallOffAnEdge(int x, int y, Direction facing) {
            Outcome outcome = new MoveCommand().execute(Optional.of(robotAt(x, y, facing)), table);

            assertInstanceOf(Outcome.Ignored.class, outcome);
        }

        @Test
        void isIgnoredBeforePlace() {
            assertInstanceOf(Outcome.Ignored.class, new MoveCommand().execute(Optional.empty(), table));
        }
    }

    @Nested
    class Left {

        @Test
        void turnsCounterClockwise() {
            Outcome outcome = new LeftCommand().execute(Optional.of(robotAt(1, 1, Direction.NORTH)), table);

            assertEquals(new Outcome.Updated(robotAt(1, 1, Direction.WEST)), outcome);
        }

        @Test
        void isIgnoredBeforePlace() {
            assertInstanceOf(Outcome.Ignored.class, new LeftCommand().execute(Optional.empty(), table));
        }
    }

    @Nested
    class Right {

        @Test
        void turnsClockwise() {
            Outcome outcome = new RightCommand().execute(Optional.of(robotAt(1, 1, Direction.NORTH)), table);

            assertEquals(new Outcome.Updated(robotAt(1, 1, Direction.EAST)), outcome);
        }

        @Test
        void isIgnoredBeforePlace() {
            assertInstanceOf(Outcome.Ignored.class, new RightCommand().execute(Optional.empty(), table));
        }
    }

    @Nested
    class Report {

        @Test
        void reportsPositionAndFacing() {
            Outcome outcome = new ReportCommand().execute(Optional.of(robotAt(1, 2, Direction.EAST)), table);

            assertEquals(new Outcome.Reported("1,2,EAST"), outcome);
        }

        @Test
        void isIgnoredBeforePlace() {
            assertInstanceOf(Outcome.Ignored.class, new ReportCommand().execute(Optional.empty(), table));
        }
    }
}
