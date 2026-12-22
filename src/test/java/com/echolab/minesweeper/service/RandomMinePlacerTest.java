package com.echolab.minesweeper.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.echolab.minesweeper.model.Coordinate;
import java.util.HashSet;
import java.util.Random;
import java.util.Set;
import org.junit.jupiter.api.Test;

class RandomMinePlacerTest {

    private final RandomMinePlacer placer = new RandomMinePlacer();

    @Test
    void placesExactMineCountOutsideFirstClickProtectionZone() {
        Coordinate first = new Coordinate(4, 4);
        for (int seed = 0; seed < 100; seed++) {
            Set<Coordinate> mines = placer.place(9, 9, 10, first, new Random(seed));
            assertEquals(10, mines.size());
            assertEquals(10, new HashSet<>(mines).size());
            for (Coordinate mine : mines) {
                assertTrue(mine.row() >= 0 && mine.row() < 9 && mine.column() >= 0 && mine.column() < 9);
                assertTrue(Math.abs(mine.row() - first.row()) > 1
                                || Math.abs(mine.column() - first.column()) > 1,
                        "地雷不得落在首击格或八邻域: " + mine);
            }
        }
    }

    @Test
    void protectionZoneIsClippedCorrectlyAtBoardCorner() {
        Coordinate first = new Coordinate(0, 0);
        Set<Coordinate> mines = placer.place(3, 3, 5, first, new Random(7));
        assertEquals(5, mines.size());
        for (Coordinate mine : mines) {
            assertTrue(mine.row() >= 2 || mine.column() >= 2);
        }
    }

    @Test
    void invalidPlacementParametersAreRejected() {
        Random random = new Random(1);
        assertThrows(IllegalArgumentException.class,
                () -> placer.place(3, 3, 1, new Coordinate(1, 1), random));
        assertThrows(IllegalArgumentException.class,
                () -> placer.place(9, 9, 10, new Coordinate(9, 0), random));
        assertThrows(IllegalArgumentException.class, () -> placer.place(9, 9, -1, new Coordinate(0, 0), random));
        assertThrows(NullPointerException.class, () -> placer.place(9, 9, 10, new Coordinate(0, 0), null));
    }
}
