package com.echolab.minesweeper.view;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.echolab.minesweeper.model.Board;
import com.echolab.minesweeper.model.Coordinate;
import com.echolab.minesweeper.model.GameStatus;
import com.echolab.minesweeper.util.Ansi;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

class BoardRendererTest {

    @Test
    void rendersAlignedPlainBoardWithRowAndColumnLabels() {
        Board board = new Board(3, 3, 1);
        board.placeMines(Set.of(new Coordinate(1, 1)));
        board.revealFrom(new Coordinate(0, 0));

        List<String> lines = new BoardRenderer(false).render(board, GameStatus.IN_PROGRESS);

        assertEquals(6, lines.size());
        assertEquals("      1  2  3", lines.get(0));
        assertEquals("    +---------+", lines.get(1));
        assertEquals("  1 | 1  #  # |", lines.get(2));
        assertEquals("  2 | #  #  # |", lines.get(3));
        assertEquals("  3 | #  #  # |", lines.get(4));
        assertEquals("    +---------+", lines.get(5));
        for (String line : lines) {
            assertFalse(line.contains("\u001B["), "关闭颜色时不应输出 ANSI 转义序列");
        }
    }

    @Test
    void wideExpertBoardRendersThirtyAlignedColumns() {
        Board board = new Board(16, 30, 99);
        List<String> lines = new BoardRenderer(false).render(board, GameStatus.IN_PROGRESS);

        assertEquals(19, lines.size());
        assertTrue(lines.get(0).contains(" 28 29 30"));
        assertEquals(5 + 30 * 3 + 1, lines.get(1).length(), "边框应与数据行等宽（含左右竖线）");
        assertEquals(lines.get(1).length(), lines.get(2).length());
        assertTrue(lines.get(2).startsWith("  1 |"));
        assertTrue(lines.get(17).startsWith(" 16 |"));
    }

    @Test
    void colorsDistinguishNumbersFlagsCoveredAndMines() {
        Board board = new Board(3, 3, 1);
        board.placeMines(Set.of(new Coordinate(1, 1)));
        board.revealFrom(new Coordinate(0, 0));
        board.toggleFlag(new Coordinate(2, 2));
        BoardRenderer renderer = new BoardRenderer(true);

        List<String> lines = renderer.render(board, GameStatus.IN_PROGRESS);
        assertEquals("  1 | " + Ansi.BRIGHT_BLUE + "1" + Ansi.RESET + "  "
                + Ansi.BRIGHT_BLACK + "#" + Ansi.RESET + "  "
                + Ansi.BRIGHT_BLACK + "#" + Ansi.RESET + " |", lines.get(2));
        assertTrue(lines.get(4).contains(Ansi.BRIGHT_YELLOW + "F" + Ansi.RESET));
        assertTrue(renderer.legend().contains("1 蓝"));
    }

    @Test
    void losingRevealsMinesInRedAndMarksWrongFlag() {
        Board board = new Board(3, 3, 2);
        board.placeMines(Set.of(new Coordinate(0, 0), new Coordinate(2, 2)));
        board.toggleFlag(new Coordinate(1, 1));
        board.revealFrom(new Coordinate(0, 0));
        board.revealAllMines();

        List<String> lines = new BoardRenderer(false).render(board, GameStatus.LOST);

        assertEquals("  1 | *  #  # |", lines.get(2));
        assertEquals("  2 | #  x  # |", lines.get(3));
        assertEquals("  3 | #  #  * |", lines.get(4));

        List<String> colored = new BoardRenderer(true).render(board, GameStatus.LOST);
        assertTrue(colored.get(2).contains(Ansi.BRIGHT_RED + "*" + Ansi.RESET));
        assertTrue(colored.get(3).contains(Ansi.BRIGHT_RED + "x" + Ansi.RESET));
    }

    @Test
    void eachAdjacentNumberUsesItsDocumentedAnsiColor() {
        List<Coordinate> ring = List.of(
                new Coordinate(0, 0), new Coordinate(0, 1), new Coordinate(0, 2),
                new Coordinate(1, 0), new Coordinate(1, 2),
                new Coordinate(2, 0), new Coordinate(2, 1), new Coordinate(2, 2));
        List<String> colors = List.of(
                Ansi.BRIGHT_BLUE, Ansi.BRIGHT_GREEN, Ansi.BRIGHT_RED, Ansi.BRIGHT_MAGENTA,
                Ansi.BRIGHT_YELLOW, Ansi.BRIGHT_CYAN, Ansi.BRIGHT_WHITE, Ansi.BRIGHT_BLACK);
        BoardRenderer renderer = new BoardRenderer(true);

        for (int adjacent = 1; adjacent <= 8; adjacent++) {
            Board board = new Board(3, 3, adjacent);
            board.placeMines(Set.copyOf(ring.subList(0, adjacent)));
            board.revealFrom(new Coordinate(1, 1));
            List<String> lines = renderer.render(board, GameStatus.IN_PROGRESS);

            String expected = colors.get(adjacent - 1) + adjacent + Ansi.RESET;
            assertTrue(lines.get(3).contains(expected),
                    "相邻雷数 " + adjacent + " 应使用预设 ANSI 颜色");
        }
    }
}
