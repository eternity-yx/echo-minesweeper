package com.echolab.minesweeper.model;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashSet;
import java.util.Set;
import org.junit.jupiter.api.Test;

class BoardTest {

    @Test
    void newBoardStartsCoveredWithoutMines() {
        Board board = new Board(9, 9, 10);

        assertEquals(9, board.getRows());
        assertEquals(9, board.getColumns());
        assertEquals(10, board.getMineCount());
        assertFalse(board.areMinesPlaced());
        for (int row = 0; row < 9; row++) {
            for (int column = 0; column < 9; column++) {
                Cell cell = board.cellAt(row, column);
                assertEquals(CellState.COVERED, cell.getState());
                assertFalse(cell.isMine());
                assertEquals(0, cell.getAdjacentMines());
            }
        }
    }

    @Test
    void invalidBoardArgumentsAreRejected() {
        assertThrows(IllegalArgumentException.class, () -> new Board(0, 9, 1));
        assertThrows(IllegalArgumentException.class, () -> new Board(9, 0, 1));
        assertThrows(IllegalArgumentException.class, () -> new Board(9, 9, -1));
        assertThrows(IllegalArgumentException.class, () -> new Board(9, 9, 81));
        Board board = new Board(3, 3, 1);
        assertThrows(IndexOutOfBoundsException.class, () -> board.cellAt(3, 0));
        assertThrows(IndexOutOfBoundsException.class, () -> board.cellAt(-1, 0));
    }

    @Test
    void placingMinesComputesAdjacentCountsIncludingEdges() {
        Board board = new Board(3, 3, 1);
        Coordinate mine = new Coordinate(1, 1);
        board.placeMines(Set.of(mine));

        assertTrue(board.areMinesPlaced());
        for (int row = 0; row < 3; row++) {
            for (int column = 0; column < 3; column++) {
                Cell cell = board.cellAt(row, column);
                if (row == 1 && column == 1) {
                    assertTrue(cell.isMine());
                } else {
                    assertEquals(1, cell.getAdjacentMines(), "每个格子都与中心雷相邻");
                }
            }
        }
        assertThrows(IllegalStateException.class, () -> board.placeMines(Set.of(new Coordinate(0, 0))));
    }

    @Test
    void minePlacementMustMatchCountAndStayInsideBoard() {
        Board board = new Board(3, 3, 2);
        assertThrows(IllegalArgumentException.class, () -> board.placeMines(Set.of(new Coordinate(0, 0))));
        Set<Coordinate> outside = new HashSet<>();
        outside.add(new Coordinate(0, 0));
        outside.add(new Coordinate(0, 3));
        assertThrows(IllegalArgumentException.class, () -> board.placeMines(outside));
        assertFalse(board.areMinesPlaced(), "失败的布雷不应留下半初始化状态");
        assertFalse(board.cellAt(0, 0).isMine());
    }

    @Test
    void cascadeRevealsConnectedZeroAreaAndNumberedBoundaryOnly() {
        // 左上区域为空白；数字格 (0,3) 是边缘；右侧地雷不被翻开，远处安全格保持覆盖。
        Board board = new Board(4, 5, 2);
        board.placeMines(Set.of(new Coordinate(1, 4), new Coordinate(3, 4)));

        board.revealFrom(new Coordinate(0, 0));

        for (int row = 0; row < 4; row++) {
            for (int column = 0; column < 4; column++) {
                assertTrue(board.cellAt(row, column).isRevealed(), "位于连通展开区域内: " + row + "," + column);
            }
        }
        assertEquals(1, board.cellAt(0, 3).getAdjacentMines());
        assertTrue(board.cellAt(1, 4).isCovered());
        assertTrue(board.cellAt(3, 4).isCovered());
        assertEquals(2, board.cellAt(2, 4).getAdjacentMines(), "该格同时邻接上下两颗雷");
        assertFalse(board.allSafeCellsRevealed());
    }

    @Test
    void cascadeDoesNotOpenFlaggedCell() {
        Board board = new Board(3, 3, 1);
        board.placeMines(Set.of(new Coordinate(2, 2)));
        board.toggleFlag(new Coordinate(1, 1));

        board.revealFrom(new Coordinate(0, 0));

        assertTrue(board.cellAt(1, 1).isFlagged());
        for (int row = 0; row < 3; row++) {
            for (int column = 0; column < 3; column++) {
                if ((row != 1 || column != 1) && !(row == 2 && column == 2)) {
                    assertTrue(board.cellAt(row, column).isRevealed(), row + "," + column);
                }
            }
        }
        assertFalse(board.allSafeCellsRevealed());
    }

    @Test
    void flagTogglesOnlyCoveredCellsAndRevealDoesNotAllowRepeatedOpen() {
        Board board = new Board(3, 3, 1);
        board.placeMines(Set.of(new Coordinate(0, 0)));

        board.toggleFlag(new Coordinate(2, 2));
        assertTrue(board.cellAt(2, 2).isFlagged());
        board.toggleFlag(new Coordinate(2, 2));
        assertTrue(board.cellAt(2, 2).isCovered());

        board.revealFrom(new Coordinate(2, 2));
        assertTrue(board.cellAt(2, 2).isRevealed());
        assertThrows(IllegalStateException.class, () -> board.toggleFlag(new Coordinate(2, 2)));
        assertThrows(IllegalStateException.class, () -> board.revealFrom(new Coordinate(2, 2)));
    }

    @Test
    void revealBeforePlacementIsRejectedButFlaggingIsAllowed() {
        Board board = new Board(3, 3, 1);
        assertThrows(IllegalStateException.class, () -> board.revealFrom(new Coordinate(0, 0)));
        board.toggleFlag(new Coordinate(0, 0));
        assertTrue(board.cellAt(0, 0).isFlagged());
        assertThrows(IllegalStateException.class, board::revealAllMines);
    }

    @Test
    void terminalBoardHelpersExposeMinesAndAutoFlagOnWin() {
        Board lost = new Board(3, 3, 2);
        lost.placeMines(Set.of(new Coordinate(0, 0), new Coordinate(2, 2)));
        lost.toggleFlag(new Coordinate(2, 2));
        lost.revealFrom(new Coordinate(0, 0));
        lost.revealAllMines();
        assertTrue(lost.cellAt(0, 0).isRevealed());
        assertTrue(lost.cellAt(2, 2).isRevealed());
        assertEquals(0, lost.countFlaggedCells());

        Board won = new Board(3, 3, 1);
        won.placeMines(Set.of(new Coordinate(0, 0)));
        won.flagRemainingMines();
        assertTrue(won.cellAt(0, 0).isFlagged());
        assertEquals(1, won.countFlaggedCells());
    }
}
