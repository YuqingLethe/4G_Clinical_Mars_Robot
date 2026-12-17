package com.yoki.marsrobot.domain;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TableTest {

    private final Table table = Table.standard();

    @Test
    void standardTableIsFiveByFive() {
        assertEquals(5, table.width());
        assertEquals(5, table.height());
    }

    @ParameterizedTest
    @CsvSource({"0, 0", "4, 0", "0, 4", "4, 4", "2, 3"})
    void containsCornersAndInteriorPositions(int x, int y) {
        assertTrue(table.contains(new Position(x, y)));
    }

    @ParameterizedTest
    @CsvSource({"-1, 0", "0, -1", "5, 0", "0, 5", "5, 5", "-1, -1"})
    void doesNotContainPositionsOffTheEdge(int x, int y) {
        assertFalse(table.contains(new Position(x, y)));
    }

    @Test
    void supportsNonSquareTables() {
        Table wide = new Table(3, 1);
        assertTrue(wide.contains(new Position(2, 0)));
        assertFalse(wide.contains(new Position(0, 1)));
    }

    @ParameterizedTest
    @CsvSource({"0, 5", "5, 0", "-1, 5"})
    void rejectsNonPositiveDimensions(int width, int height) {
        assertThrows(IllegalArgumentException.class, () -> new Table(width, height));
    }
}
