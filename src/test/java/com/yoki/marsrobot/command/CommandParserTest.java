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

import java.util.Arrays;
import java.util.Locale;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.params.provider.Arguments.arguments;

class CommandParserTest {

    private final CommandParser parser = new CommandParser();

    private String reasonFor(String line) {
        return assertInstanceOf(ParseResult.Invalid.class, parser.parse(line)).reason();
    }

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
            assertEquals(new ParseResult.Parsed(new PlaceCommand(new Position(x, y), facing)), parser.parse(line));
        }

        @Test
        void parsesOffTableCoordinatesAndLeavesBoundsCheckToExecution() {
            assertEquals(new ParseResult.Parsed(new PlaceCommand(new Position(-1, 7), Direction.NORTH)),
                    parser.parse("PLACE -1,7,NORTH"));
        }

        // Reasons contain single quotes, so use " as the CSV quote character.
        @ParameterizedTest
        @CsvSource(delimiter = '|', quoteCharacter = '"', value = {
                "PLACE                     | PLACE expects X,Y,F",
                "PLACE 1,2                 | PLACE expects X,Y,F",
                "PLACE 1,2,NORTH,3         | PLACE expects X,Y,F",
                "PLACE 1 2 NORTH           | PLACE expects X,Y,F",
                "PLACE 1,,NORTH            | PLACE needs whole-number coordinates, got '1',''",
                "PLACE a,2,NORTH           | PLACE needs whole-number coordinates, got 'a','2'",
                "PLACE 1.5,2,NORTH         | PLACE needs whole-number coordinates",
                "PLACE 99999999999,0,NORTH | PLACE coordinates are out of range",
                "PLACE 1,2,UP              | 'UP' is not a direction (NORTH, EAST, SOUTH, WEST)",
                "PLACE1,2,NORTH            | unknown command 'PLACE1,2,NORTH'",
        })
        void explainsMalformedPlacement(String line, String expectedReason) {
            assertTrue(reasonFor(line).startsWith(expectedReason), () -> "reason was: " + reasonFor(line));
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
            assertEquals(new ParseResult.Parsed(expected), parser.parse(line));
        }

        @ParameterizedTest
        @CsvSource(delimiter = '|', value = {
                "MOVE 2     | MOVE takes no arguments",
                "left LEFT  | LEFT takes no arguments",
                "REPORT now | REPORT takes no arguments",
        })
        void explainsKeywordWithExtraText(String line, String expectedReason) {
            assertEquals(expectedReason, reasonFor(line));
        }
    }

    @Nested
    class Other {

        @ParameterizedTest
        @NullAndEmptySource
        @ValueSource(strings = {"   ", "\t"})
        void reportsEmptyLine(String line) {
            assertEquals("empty line", reasonFor(line));
        }

        @ParameterizedTest
        @ValueSource(strings = {"JUMP", "NORTH", "MOVEX"})
        void listsValidKeywordsForUnknownCommand(String line) {
            assertEquals("unknown command '" + line + "' (expected PLACE, MOVE, LEFT, RIGHT or REPORT)",
                    reasonFor(line));
        }

        /**
         * Guards the hand-written keyword list in the "unknown command" message: every command
         * class must be accepted by the parser and listed in the message, and nothing else may be.
         * Keywords are derived from the sealed {@link Command} hierarchy (MoveCommand -> MOVE).
         */
        @Test
        void unknownCommandMessageListsExactlyTheCommandsThatExist() {
            Set<String> commandKeywords = concreteCommandTypes(Command.class)
                    .map(type -> type.getSimpleName().replace("Command", "").toUpperCase(Locale.ROOT))
                    .collect(Collectors.toSet());

            String reason = reasonFor("JUMP");
            String listed = reason.substring(reason.indexOf("(expected ") + "(expected ".length(), reason.length() - 1);
            assertEquals(commandKeywords, Set.of(listed.split(", | or ")), "keywords in message: " + reason);

            for (String keyword : commandKeywords) {
                ParseResult result = parser.parse(keyword);
                boolean recognised = !(result instanceof ParseResult.Invalid invalid)
                        || !invalid.reason().startsWith("unknown command");
                assertTrue(recognised, keyword + " has a command class but the parser does not recognise it");
            }
        }

        private static Stream<Class<?>> concreteCommandTypes(Class<?> type) {
            return type.isSealed()
                    ? Arrays.stream(type.getPermittedSubclasses()).flatMap(Other::concreteCommandTypes)
                    : Stream.of(type);
        }

        @Test
        void shortensHugeInputInReason() {
            String reason = reasonFor("X".repeat(500));

            assertTrue(reason.contains("'" + "X".repeat(19) + "…'"), reason);
            assertTrue(reason.length() < 100, reason);
        }
    }
}
