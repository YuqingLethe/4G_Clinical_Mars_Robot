package com.yoki.marsrobot.domain;

import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class PositionTest {

    @Nested
    class Translate {

        @ParameterizedTest
        @CsvSource({"NORTH, 2, 3", "EAST, 3, 2", "SOUTH, 2, 1", "WEST, 1, 2"})
        void movesOneUnitInDirection(Direction direction, int expectedX, int expectedY) {
            assertEquals(new Position(expectedX, expectedY), new Position(2, 2).translate(direction));
        }

        @Test
        void rejectsMissingDirection() {
            assertThrows(NullPointerException.class, () -> new Position(2, 2).translate(null));
        }
    }
}
