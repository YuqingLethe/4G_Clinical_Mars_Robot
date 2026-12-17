package com.yoki.marsrobot.domain;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.EnumSource;

import static org.junit.jupiter.api.Assertions.assertEquals;

class DirectionTest {

    @ParameterizedTest
    @CsvSource({"NORTH, WEST", "WEST, SOUTH", "SOUTH, EAST", "EAST, NORTH"})
    void leftRotatesCounterClockwise(Direction from, Direction expected) {
        assertEquals(expected, from.left());
    }

    @ParameterizedTest
    @CsvSource({"NORTH, EAST", "EAST, SOUTH", "SOUTH, WEST", "WEST, NORTH"})
    void rightRotatesClockwise(Direction from, Direction expected) {
        assertEquals(expected, from.right());
    }

    @ParameterizedTest
    @EnumSource(Direction.class)
    void fourTurnsInTheSameDirectionReturnToStart(Direction start) {
        assertEquals(start, start.left().left().left().left());
        assertEquals(start, start.right().right().right().right());
    }

    @ParameterizedTest
    @EnumSource(Direction.class)
    void leftThenRightCancelsOut(Direction start) {
        assertEquals(start, start.left().right());
    }

    @Test
    void northIncreasesYAndEastIncreasesX() {
        assertEquals(1, Direction.NORTH.dy());
        assertEquals(0, Direction.NORTH.dx());
        assertEquals(1, Direction.EAST.dx());
        assertEquals(0, Direction.EAST.dy());
    }
}
