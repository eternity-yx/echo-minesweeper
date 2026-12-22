package com.echolab.minesweeper.view;

import com.echolab.minesweeper.model.Board;
import com.echolab.minesweeper.model.Cell;
import com.echolab.minesweeper.model.GameStatus;
import com.echolab.minesweeper.util.Ansi;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * 纯展示组件：把棋盘状态转换为对齐的文本行，不修改任何领域对象。
 */
public final class BoardRenderer {

    private static final String COVERED_SYMBOL = "#";
    private static final String EMPTY_SYMBOL = ".";
    private static final String FLAG_SYMBOL = "F";
    private static final String MINE_SYMBOL = "*";
    private static final String WRONG_FLAG_SYMBOL = "x";

    private final boolean colorEnabled;

    public BoardRenderer(boolean colorEnabled) {
        this.colorEnabled = colorEnabled;
    }

    public List<String> render(Board board, GameStatus status) {
        Objects.requireNonNull(board, "board");
        Objects.requireNonNull(status, "status");
        List<String> lines = new ArrayList<>();
        lines.add(columnHeader(board.getColumns()));
        String border = borderLine(board.getColumns());
        lines.add(border);
        for (int row = 0; row < board.getRows(); row++) {
            StringBuilder line = new StringBuilder(String.format("%3d |", row + 1));
            for (int column = 0; column < board.getColumns(); column++) {
                line.append(' ').append(tokenFor(board.cellAt(row, column), status)).append(' ');
            }
            line.append('|');
            lines.add(line.toString());
        }
        lines.add(border);
        return lines;
    }

    public String legend() {
        return "图例：# 未翻开   . 空白   F 旗帜   * 地雷   x 错误旗帜   数字：1 蓝  2 绿  3 红  4 品红  5 黄  6 青  7 白  8 灰";
    }

    private String columnHeader(int columns) {
        StringBuilder header = new StringBuilder("     ");
        for (int column = 1; column <= columns; column++) {
            header.append(String.format(" %-2d", column));
        }
        return header.toString().stripTrailing();
    }

    private String borderLine(int columns) {
        return "    +" + "---".repeat(columns) + "+";
    }

    private String tokenFor(Cell cell, GameStatus status) {
        if (status == GameStatus.LOST && cell.isMine()) {
            return paint(MINE_SYMBOL, Ansi.BRIGHT_RED);
        }
        if (cell.isFlagged()) {
            if (status == GameStatus.LOST) {
                return paint(WRONG_FLAG_SYMBOL, Ansi.BRIGHT_RED);
            }
            return paint(FLAG_SYMBOL, Ansi.BRIGHT_YELLOW);
        }
        if (cell.isRevealed()) {
            if (cell.isMine()) {
                return paint(MINE_SYMBOL, Ansi.BRIGHT_RED);
            }
            int adjacent = cell.getAdjacentMines();
            if (adjacent == 0) {
                return paint(EMPTY_SYMBOL, Ansi.BRIGHT_BLACK);
            }
            return paint(Integer.toString(adjacent), numberColor(adjacent));
        }
        return paint(COVERED_SYMBOL, Ansi.BRIGHT_BLACK);
    }

    private String numberColor(int adjacent) {
        return switch (adjacent) {
            case 1 -> Ansi.BRIGHT_BLUE;
            case 2 -> Ansi.BRIGHT_GREEN;
            case 3 -> Ansi.BRIGHT_RED;
            case 4 -> Ansi.BRIGHT_MAGENTA;
            case 5 -> Ansi.BRIGHT_YELLOW;
            case 6 -> Ansi.BRIGHT_CYAN;
            case 7 -> Ansi.BRIGHT_WHITE;
            default -> Ansi.BRIGHT_BLACK;
        };
    }

    private String paint(String symbol, String color) {
        return Ansi.style(symbol, color, colorEnabled);
    }
}
