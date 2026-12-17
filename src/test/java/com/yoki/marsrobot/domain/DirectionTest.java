package com.yoki.marsrobot.domain;

import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.EnumSource;

import static org.junit.jupiter.api.Assertions.assertEquals;

class DirectionTest {

    @Nested
    class Left {

        @ParameterizedTest
        @CsvSource({"NORTH, WEST", "WEST, SOUTH", "SOUTH, EAST", "EAST, NORTH"})
        void rotatesCounterClockwise(Direction from, Direction expected) {
            assertEquals(expected, from.left());
        }

        @ParameterizedTest
        @EnumSource(Direction.class)
        void fourTimesReturnsToStart(Direction start) {
            assertEquals(start, start.left().left().left().left());
        }

        @ParameterizedTest
        @EnumSource(Direction.class)
        void isUndoneByRight(Direction start) {
            assertEquals(start, start.left().right());
        }
    }

    @Nested
    class Right {

        @ParameterizedTest
        @CsvSource({"NORTH, EAST", "EAST, SOUTH", "SOUTH, WEST", "WEST, NORTH"})
        void rotatesClockwise(Direction from, Direction expected) {
            assertEquals(expected, from.right());
        }

        @ParameterizedTest
        @EnumSource(Direction.class)
        void fourTimesReturnsToStart(Direction start) {
            assertEquals(start, start.right().right().right().right());
        }

        @ParameterizedTest
        @EnumSource(Direction.class)
        void isUndoneByLeft(Direction start) {
            assertEquals(start, start.right().left());
        }
    }

    @Nested
    class Step {

        @Test
        void northIncreasesY() {
            assertEquals(0, Direction.NORTH.dx());
            assertEquals(1, Direction.NORTH.dy());
        }

        @Test
        void eastIncreasesX() {
            assertEquals(1, Direction.EAST.dx());
            assertEquals(0, Direction.EAST.dy());
        }
    }
}
