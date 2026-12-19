package com.yoki.marsrobot.simulation;

import com.yoki.marsrobot.command.Outcome;
import com.yoki.marsrobot.domain.Direction;
import com.yoki.marsrobot.domain.Position;
import com.yoki.marsrobot.domain.Robot;
import com.yoki.marsrobot.domain.Table;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;

class SimulatorTest {

    private final Simulator simulator = new Simulator();

    @Nested
    class Constructor {

        @Test
        void rejectsMissingTable() {
            assertThrows(NullPointerException.class, () -> new Simulator(null));
        }

        @Test
        void startsWithNoRobotOnTheTable() {
            assertEquals(Optional.empty(), simulator.robot());
        }
    }

    @Nested
    class Execute {

        @ParameterizedTest
        @NullAndEmptySource
        @ValueSource(strings = {"   ", "# a comment", "   # indented comment"})
        void skipsBlankLinesAndComments(String line) {
            assertEquals(Optional.empty(), simulator.execute(line));
        }

        @Test
        void ignoresInvalidLineWithReason() {
            Outcome outcome = simulator.execute("JUMP").orElseThrow();

            assertEquals(new Outcome.Ignored("invalid command ignored: unknown command 'JUMP' "
                    + "(expected PLACE, MOVE, LEFT, RIGHT or REPORT)"), outcome);
        }

        @Test
        void runsCommandFollowedByTrailingComment() {
            simulator.execute("PLACE 1,2,EAST   # start here");
            simulator.execute("MOVE#no space needed");

            assertEquals(Optional.of(new Robot(new Position(2, 2), Direction.EAST)), simulator.robot());
        }

        @Test
        void excludesTrailingCommentFromInvalidReason() {
            Outcome outcome = simulator.execute("PLACE 1,2,UP  # bad direction").orElseThrow();

            assertEquals(new Outcome.Ignored("invalid command ignored: "
                    + "'UP' is not a direction (NORTH, EAST, SOUTH, WEST)"), outcome);
        }

        @Test
        void keepsRobotAfterUpdate() {
            simulator.execute("PLACE 1,2,EAST");

            assertEquals(Optional.of(new Robot(new Position(1, 2), Direction.EAST)), simulator.robot());
        }

        @Test
        void returnsReportImmediately() {
            simulator.execute("PLACE 0,0,NORTH");

            assertEquals(Optional.of(new Outcome.Reported("0,0,NORTH")), simulator.execute("REPORT"));
        }

        @Test
        void leavesRobotUnchangedWhenCommandIsIgnored() {
            simulator.execute("PLACE 0,4,NORTH");

            assertInstanceOf(Outcome.Ignored.class, simulator.execute("MOVE").orElseThrow());
            assertEquals(Optional.of(new Robot(new Position(0, 4), Direction.NORTH)), simulator.robot());
        }
    }

    @Nested
    class Run {

        @Test
        void classicExampleMoveNorth() {
            assertEquals(List.of("0,1,NORTH"), simulator.run(List.of(
                    "PLACE 0,0,NORTH",
                    "MOVE",
                    "REPORT")));
        }

        @Test
        void classicExampleTurnLeft() {
            assertEquals(List.of("0,0,WEST"), simulator.run(List.of(
                    "PLACE 0,0,NORTH",
                    "LEFT",
                    "REPORT")));
        }

        @Test
        void classicExampleCombinedMoves() {
            assertEquals(List.of("3,3,NORTH"), simulator.run(List.of(
                    "PLACE 1,2,EAST",
                    "MOVE",
                    "MOVE",
                    "LEFT",
                    "MOVE",
                    "REPORT")));
        }

        @Test
        void discardsCommandsBeforeFirstValidPlace() {
            assertEquals(List.of("1,1,SOUTH"), simulator.run(List.of(
                    "MOVE",
                    "REPORT",
                    "PLACE 9,9,NORTH",
                    "LEFT",
                    "PLACE 1,1,SOUTH",
                    "REPORT")));
        }

        @Test
        void keepsPositionWhenLaterPlaceIsOffTheTable() {
            assertEquals(List.of("2,2,EAST"), simulator.run(List.of(
                    "PLACE 2,2,EAST",
                    "PLACE 5,5,NORTH",
                    "REPORT")));
        }

        @Test
        void allowsRePlacing() {
            assertEquals(List.of("0,0,NORTH", "4,4,WEST"), simulator.run(List.of(
                    "PLACE 0,0,NORTH",
                    "REPORT",
                    "PLACE 4,4,WEST",
                    "REPORT")));
        }

        @Test
        void continuesAfterPreventingAFall() {
            assertEquals(List.of("0,0,SOUTH", "1,0,EAST"), simulator.run(List.of(
                    "PLACE 0,0,SOUTH",
                    "MOVE",
                    "REPORT",
                    "LEFT",
                    "MOVE",
                    "REPORT")));
        }

        @Test
        void walksTheWholePerimeterWithoutFalling() {
            List<String> lines = new ArrayList<>(List.of("PLACE 0,0,NORTH"));
            for (int side = 0; side < 4; side++) {
                lines.addAll(List.of("MOVE", "MOVE", "MOVE", "MOVE", "MOVE", "MOVE", "RIGHT"));
            }
            lines.add("REPORT");

            assertEquals(List.of("0,0,NORTH"), simulator.run(lines));
        }

        @Test
        void producesNoOutputWithoutPlace() {
            assertEquals(List.of(), simulator.run(List.of("MOVE", "LEFT", "REPORT")));
        }

        @Test
        void skipsInvalidAndCommentLinesInBetween() {
            assertEquals(List.of("1,0,EAST"), simulator.run(List.of(
                    "# start in the corner",
                    "PLACE 0,0,EAST",
                    "",
                    "FLY",
                    "move",
                    "REPORT")));
        }

        @Test
        void respectsCustomTableSize() {
            Simulator small = new Simulator(new Table(2, 2));

            assertEquals(List.of("1,1,NORTH"), small.run(List.of(
                    "PLACE 2,2,NORTH",
                    "PLACE 1,1,NORTH",
                    "MOVE",
                    "REPORT")));
        }
    }
}
