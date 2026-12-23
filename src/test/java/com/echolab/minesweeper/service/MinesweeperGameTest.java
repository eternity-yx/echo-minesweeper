package com.echolab.minesweeper.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.echolab.minesweeper.model.Board;
import com.echolab.minesweeper.model.Cell;
import com.echolab.minesweeper.model.Coordinate;
import com.echolab.minesweeper.model.Difficulty;
import com.echolab.minesweeper.model.GameStatus;
import java.util.HashSet;
import java.util.Random;
import java.util.Set;
import java.util.concurrent.atomic.AtomicLong;
import org.junit.jupiter.api.Test;

class MinesweeperGameTest {

    private static final Set<Coordinate> FIXED_MINES = Set.of(
            new Coordinate(6, 0), new Coordinate(6, 1), new Coordinate(6, 2),
            new Coordinate(6, 3), new Coordinate(6, 4),
            new Coordinate(8, 0), new Coordinate(8, 1), new Coordinate(8, 2),
            new Coordinate(8, 3), new Coordinate(8, 4));

    private static MinesweeperGame fixedGame(AtomicLong clock) {
        return new MinesweeperGame(Difficulty.BEGINNER,
                (rows, columns, mineCount, firstOpening, random) -> FIXED_MINES,
                new Random(0), clock::get);
    }

    private static long countMines(Board board) {
        long count = 0;
        for (int row = 0; row < board.getRows(); row++) {
            for (int column = 0; column < board.getColumns(); column++) {
                if (board.cellAt(row, column).isMine()) {
                    count++;
                }
            }
        }
        return count;
    }

    @Test
    void minesArePlacedOnlyAfterFirstValidOpenAndFirstClickIsAlwaysSafe() {
        for (int seed = 0; seed < 60; seed++) {
            MinesweeperGame game = new MinesweeperGame(Difficulty.BEGINNER, new Random(seed), System::nanoTime);
            assertFalse(game.getBoard().areMinesPlaced());
            MoveResult result = game.open(1, 1);
            assertTrue(result.accepted());
            assertTrue(game.getBoard().areMinesPlaced());
            assertEquals(Difficulty.BEGINNER.mineCount(), countMines(game.getBoard()));
            Cell first = game.getBoard().cellAt(0, 0);
            assertFalse(first.isMine());
            assertTrue(first.isRevealed());
            assertEquals(0, first.getAdjacentMines(), "首击格位于安全保护圈中心");
            assertFalse(game.getStatus() == GameStatus.LOST);
        }
    }

    @Test
    void invalidOrFlaggedOpenDoesNotPlaceMinesOrStartTimer() {
        AtomicLong clock = new AtomicLong(5_000_000_000L);
        MinesweeperGame game = fixedGame(clock);

        assertFalse(game.open(0, 1).accepted());
        assertFalse(game.open(1, 10).accepted());
        assertFalse(game.getBoard().areMinesPlaced());
        assertEquals(0, game.getElapsedSeconds());

        assertTrue(game.toggleFlag(1, 1).accepted());
        MoveResult locked = game.open(1, 1);
        assertFalse(locked.accepted());
        assertTrue(locked.message().contains("已插旗"));
        assertFalse(game.getBoard().areMinesPlaced());
        assertEquals(0, game.getElapsedSeconds());
        assertTrue(game.toggleFlag(1, 1).accepted());
        assertTrue(game.open(1, 1).accepted());
        assertTrue(game.getBoard().cellAt(0, 0).isRevealed());
    }

    @Test
    void flagsFollowCoveredFlaggedAndRevealedStateRules() {
        MinesweeperGame game = fixedGame(new AtomicLong(0));
        assertTrue(game.toggleFlag(2, 2).accepted());
        assertTrue(game.getBoard().cellAt(1, 1).isFlagged());
        assertTrue(game.toggleFlag(2, 2).accepted());
        assertTrue(game.getBoard().cellAt(1, 1).isCovered());

        assertTrue(game.open(1, 1).accepted());
        assertTrue(game.getBoard().cellAt(0, 0).isRevealed());
        MoveResult repeatedOpen = game.open(1, 1);
        assertFalse(repeatedOpen.accepted());
        assertTrue(repeatedOpen.message().contains("已经翻开"));
        MoveResult flagRevealed = game.toggleFlag(1, 1);
        assertFalse(flagRevealed.accepted());
        assertTrue(flagRevealed.message().contains("不能插旗"));
        assertEquals(0, game.getBoard().countFlaggedCells());
    }

    @Test
    void steppingOnMineLosesAndRevealsAllMinesThenLocksGame() {
        AtomicLong clock = new AtomicLong(0);
        MinesweeperGame game = fixedGame(clock);
        assertTrue(game.open(1, 1).accepted());
        clock.set(4_500_000_000L);
        assertTrue(game.toggleFlag(9, 2).accepted());
        MoveResult boom = game.open(9, 1);
        assertTrue(boom.accepted());
        assertTrue(boom.message().contains("踩到了地雷"));
        assertEquals(GameStatus.LOST, game.getStatus());
        for (Coordinate mine : FIXED_MINES) {
            assertTrue(game.getBoard().cellAt(mine).isRevealed(), "失败后所有雷位都应展示: " + mine);
        }
        long elapsedAtLoss = game.getElapsedSeconds();
        assertEquals(4L, elapsedAtLoss);
        clock.set(50_000_000_000L);
        assertEquals(elapsedAtLoss, game.getElapsedSeconds(), "终局后计时应停止");
        assertFalse(game.open(2, 2).accepted());
        assertFalse(game.toggleFlag(3, 3).accepted());
        assertEquals(GameStatus.LOST, game.getStatus());
    }

    @Test
    void revealingEverySafeCellWinsAutoFlagsMinesAndFreezesTimer() {
        AtomicLong clock = new AtomicLong(10_000_000_000L);
        MinesweeperGame game = fixedGame(clock);
        assertTrue(game.open(1, 1).accepted());
        assertTrue(game.isInProgress(), "首击不应直接结束棋盘");
        clock.set(13_250_000_000L);
        assertEquals(3L, game.getElapsedSeconds());

        Board board = game.getBoard();
        outer:
        for (int row = 1; row <= board.getRows(); row++) {
            for (int column = 1; column <= board.getColumns(); column++) {
                if (game.getStatus() != GameStatus.IN_PROGRESS) {
                    break outer;
                }
                Cell cell = board.cellAt(row - 1, column - 1);
                if (!cell.isMine() && cell.isCovered()) {
                    clock.addAndGet(200_000_000L);
                    assertTrue(game.open(row, column).accepted());
                }
            }
        }

        assertEquals(GameStatus.WON, game.getStatus());
        assertTrue(board.allSafeCellsRevealed());
        for (Coordinate mine : FIXED_MINES) {
            assertTrue(board.cellAt(mine).isFlagged(), "获胜后应为雷格补旗: " + mine);
        }
        assertEquals(FIXED_MINES.size(), board.countFlaggedCells());
        long elapsedAtWin = game.getElapsedSeconds();
        clock.addAndGet(90_000_000_000L);
        assertEquals(elapsedAtWin, game.getElapsedSeconds());
        assertFalse(game.open(2, 2).accepted());
        assertFalse(game.toggleFlag(2, 2).accepted());
    }

    @Test
    void elapsedSecondsStartAtZeroAndFirstOpenEstablishesBaseline() {
        AtomicLong clock = new AtomicLong(42_000_000_000L);
        MinesweeperGame game = fixedGame(clock);
        assertEquals(0, game.getElapsedSeconds());
        clock.addAndGet(9_000_000_000L);
        assertEquals(0, game.getElapsedSeconds());
        assertTrue(game.toggleFlag(3, 3).accepted());
        assertEquals(0, game.getElapsedSeconds());
        assertTrue(game.open(1, 1).accepted());
        assertEquals(0, game.getElapsedSeconds());
        clock.addAndGet(1_999_999_999L);
        assertEquals(1, game.getElapsedSeconds());
    }

    @Test
    void timerWorksAcrossNegativeNanotimeValuesAndStillFreezesAtLoss() {
        AtomicLong clock = new AtomicLong(-5_000_000_000L);
        MinesweeperGame game = fixedGame(clock);
        assertTrue(game.open(1, 1).accepted());
        assertEquals(0, game.getElapsedSeconds());

        clock.set(-3_000_000_000L);
        assertEquals(2, game.getElapsedSeconds(), "起始纳秒为负时仍须正确计算经过秒数");
        assertTrue(game.open(8, 1).accepted());
        clock.set(-2_000_000_000L);
        assertEquals(3, game.getElapsedSeconds(), "后续合法翻开不得因起始值为负而重设计时基线");

        MoveResult boom = game.open(9, 1);
        assertTrue(boom.accepted());
        assertEquals(GameStatus.LOST, game.getStatus());
        clock.set(1_000_000_000L);
        assertEquals(3, game.getElapsedSeconds(), "终局时刻为负也必须冻结计时");
    }

    @Test
    void injectedMinePlacerMustRespectWholeFirstClickProtectionZone() {
        int[][] forbiddenOffsets = {
                {-1, -1}, {-1, 0}, {-1, 1}, {0, -1}, {0, 1}, {1, -1}, {1, 0}, {1, 1}
        };
        for (int[] offset : forbiddenOffsets) {
            HashSet<Coordinate> badMines = new HashSet<>(FIXED_MINES);
            badMines.remove(new Coordinate(8, 4));
            badMines.add(new Coordinate(offset[0] + 5, offset[1] + 5));
            MinesweeperGame game = new MinesweeperGame(Difficulty.BEGINNER,
                    (rows, columns, mineCount, firstOpening, random) -> badMines,
                    new Random(0), System::nanoTime);

            IllegalStateException error = assertThrows(IllegalStateException.class, () -> game.open(6, 6));
            assertTrue(error.getMessage().contains("首击安全"));
            assertFalse(game.getBoard().areMinesPlaced(), "违反保护圈的布局必须在落盘前整体拒绝");
            assertTrue(game.getBoard().cellAt(5, 5).isCovered());
            assertEquals(GameStatus.IN_PROGRESS, game.getStatus());
            assertEquals(0, game.getElapsedSeconds());
        }
    }

    @Test
    void extremeIntegerCoordinatesAreRejectedWithoutChangingState() {
        AtomicLong clock = new AtomicLong(0);
        MinesweeperGame game = fixedGame(clock);
        int[][] invalid = {
                {Integer.MIN_VALUE, 1}, {1, Integer.MIN_VALUE}, {Integer.MAX_VALUE, 1},
                {1, Integer.MAX_VALUE}, {0, 0}, {-1, 5}, {10, 1}, {1, 10}
        };
        for (int[] coordinate : invalid) {
            MoveResult open = game.open(coordinate[0], coordinate[1]);
            assertFalse(open.accepted());
            assertTrue(open.message().contains("超出范围"));
            MoveResult flag = game.toggleFlag(coordinate[0], coordinate[1]);
            assertFalse(flag.accepted());
            assertTrue(flag.message().contains("超出范围"));
        }
        assertFalse(game.getBoard().areMinesPlaced());
        assertEquals(0, game.getElapsedSeconds());
        assertEquals(GameStatus.IN_PROGRESS, game.getStatus());
    }
}
