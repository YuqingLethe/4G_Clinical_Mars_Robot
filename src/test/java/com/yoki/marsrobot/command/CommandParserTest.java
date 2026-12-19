package com.yoki.marsrobot.command;

import com.yoki.marsrobot.domain.Direction;
import com.yoki.marsrobot.domain.Position;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.Optional;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.params.provider.Arguments.arguments;

class CommandParserTest {

    private final CommandParser parser = new CommandParser();

    @Nested
    class Place {

        @ParameterizedTest
        @CsvSource(delimiter = '|', value = {
                "PLACE 1,2,NORTH          | 1 | 2 | NORTH",
                "place 0,4,south          | 0 | 4 | SOUTH",
                "'  PLACE 3 , 1 , East  ' | 3 | 1 | EAST",
                "'PLACE\t4,0,WEST'        | 4 | 0 | WEST",
        })
        void parsesValidPlacement(String line, int x, int y, Direction facing) {
            assertEquals(Optional.of(new PlaceCommand(new Position(x, y), facing)), parser.parse(line));
        }

        @Test
        void parsesOffTableCoordinatesAndLeavesBoundsCheckToExecution() {
            assertEquals(Optional.of(new PlaceCommand(new Position(-1, 7), Direction.NORTH)),
                    parser.parse("PLACE -1,7,NORTH"));
        }

        @ParameterizedTest
        @ValueSource(strings = {
                "PLACE",
                "PLACE 1,2",
                "PLACE 1,2,NORTH,3",
                "PLACE 1,,NORTH",
                "PLACE a,2,NORTH",
                "PLACE 1.5,2,NORTH",
                "PLACE 1,2,UP",
                "PLACE 1 2 NORTH",
                "PLACE1,2,NORTH",
                "PLACE 99999999999,0,NORTH",
        })
        void rejectsMalformedPlacement(String line) {
            assertEquals(Optional.empty(), parser.parse(line));
        }
    }

    @Nested
    class Keywords {

        static Stream<Arguments> keywordLines() {
            return Stream.of(
                    arguments("MOVE", new MoveCommand()),
                    arguments("move", new MoveCommand()),
                    arguments("  Left  ", new LeftCommand()),
                    arguments("RIGHT", new RightCommand()),
                    arguments("report", new ReportCommand()));
        }

        @ParameterizedTest
        @MethodSource("keywordLines")
        void parsesKeywordCaseInsensitively(String line, Command expected) {
            assertEquals(Optional.of(expected), parser.parse(line));
        }

        @ParameterizedTest
        @ValueSource(strings = {"MOVE 2", "LEFT LEFT", "REPORT now", "MOVEX"})
        void rejectsKeywordWithExtraText(String line) {
            assertEquals(Optional.empty(), parser.parse(line));
        }
    }

    @Nested
    class Other {

        @ParameterizedTest
        @NullAndEmptySource
        @ValueSource(strings = {"   ", "JUMP", "# comment", "NORTH"})
        void returnsEmptyForAnythingElse(String line) {
            assertEquals(Optional.empty(), parser.parse(line));
        }
    }
}
