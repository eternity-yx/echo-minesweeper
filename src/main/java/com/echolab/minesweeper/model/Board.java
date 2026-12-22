package com.echolab.minesweeper.model;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.Objects;
import java.util.Set;

/**
 * 扫雷棋盘：持有格子网格，并封装布雷、翻开、级联展开与插旗等受控状态变更。
 */
public final class Board {

    private static final int[][] NEIGHBOR_OFFSETS = {
            {-1, -1}, {-1, 0}, {-1, 1},
            {0, -1},           {0, 1},
            {1, -1},  {1, 0},  {1, 1}
    };

    private final int rows;
    private final int columns;
    private final int mineCount;
    private final Cell[][] cells;
    private boolean minesPlaced;

    public Board(int rows, int columns, int mineCount) {
        if (rows < 1 || columns < 1) {
            throw new IllegalArgumentException("棋盘的行数和列数必须为正数");
        }
        if (mineCount < 0 || mineCount >= rows * columns) {
            throw new IllegalArgumentException("雷数必须在 0 到总格数减一之间");
        }
        this.rows = rows;
        this.columns = columns;
        this.mineCount = mineCount;
        this.cells = new Cell[rows][columns];
        for (int row = 0; row < rows; row++) {
            for (int column = 0; column < columns; column++) {
                cells[row][column] = new Cell();
            }
        }
    }

    public int getRows() {
        return rows;
    }

    public int getColumns() {
        return columns;
    }

    public int getMineCount() {
        return mineCount;
    }

    public boolean areMinesPlaced() {
        return minesPlaced;
    }

    public boolean isInside(int row, int column) {
        return row >= 0 && row < rows && column >= 0 && column < columns;
    }

    public Cell cellAt(int row, int column) {
        if (!isInside(row, column)) {
            throw new IndexOutOfBoundsException("坐标超出棋盘范围");
        }
        return cells[row][column];
    }

    public Cell cellAt(Coordinate coordinate) {
        Objects.requireNonNull(coordinate, "coordinate");
        return cellAt(coordinate.row(), coordinate.column());
    }

    /**
     * 一次性布置地雷并计算每个安全格的相邻雷数。只允许布置一次。
     */
    public void placeMines(Set<Coordinate> mineCoordinates) {
        Objects.requireNonNull(mineCoordinates, "mineCoordinates");
        if (minesPlaced) {
            throw new IllegalStateException("地雷已经布置，不能重复布雷");
        }
        if (mineCoordinates.size() != mineCount) {
            throw new IllegalArgumentException("布雷数量必须等于棋盘设定的雷数");
        }
        for (Coordinate coordinate : mineCoordinates) {
            if (coordinate == null || !isInside(coordinate.row(), coordinate.column())) {
                throw new IllegalArgumentException("待布置的地雷坐标必须在棋盘内");
            }
        }

        for (Coordinate coordinate : mineCoordinates) {
            cellAt(coordinate).placeMine();
        }
        minesPlaced = true;

        for (int row = 0; row < rows; row++) {
            for (int column = 0; column < columns; column++) {
                Cell cell = cells[row][column];
                if (!cell.isMine()) {
                    cell.setAdjacentMines(countAdjacentMines(row, column));
                }
            }
        }
    }

    /**
     * 翻开一个格子。若它是相邻雷数为 0 的安全格，则用 BFS 自动展开连通的空白区域，
     * 并翻开空白区域边缘的数字格；旗帜格不会被自动翻开。
     */
    public void revealFrom(Coordinate origin) {
        requireMinesPlaced();
        Objects.requireNonNull(origin, "origin");
        Cell start = cellAt(origin);
        if (start.getState() != CellState.COVERED) {
            throw new IllegalStateException("只有未翻开且未插旗的格子可以翻开");
        }
        start.reveal();
        if (start.isMine() || start.getAdjacentMines() > 0) {
            return;
        }

        Deque<Coordinate> queue = new ArrayDeque<>();
        queue.addLast(origin);
        while (!queue.isEmpty()) {
            Coordinate current = queue.removeFirst();
            for (Coordinate neighbor : getNeighbors(current)) {
                Cell neighborCell = cellAt(neighbor);
                if (!neighborCell.isCovered()) {
                    continue;
                }
                neighborCell.reveal();
                if (neighborCell.getAdjacentMines() == 0) {
                    queue.addLast(neighbor);
                }
            }
        }
    }

    /**
     * 在未翻开与已插旗之间切换。已翻开的格子不可插旗。
     * 插旗只改变标记，不需要等待布雷，因此允许在首次翻开前使用。
     */
    public void toggleFlag(Coordinate coordinate) {
        Cell cell = cellAt(coordinate);
        if (cell.isRevealed()) {
            throw new IllegalStateException("已翻开的格子不能插旗");
        }
        cell.toggleFlag();
    }

    /**
     * 踩雷后揭示所有地雷，包括此前被误插旗的地雷，供玩家核对。
     */
    public void revealAllMines() {
        requireMinesPlaced();
        for (int row = 0; row < rows; row++) {
            for (int column = 0; column < columns; column++) {
                Cell cell = cells[row][column];
                if (cell.isMine()) {
                    cell.forceRevealMine();
                }
            }
        }
    }

    /**
     * 获胜时替玩家为剩余地雷补旗，让终局棋盘更直观。
     */
    public void flagRemainingMines() {
        requireMinesPlaced();
        for (int row = 0; row < rows; row++) {
            for (int column = 0; column < columns; column++) {
                Cell cell = cells[row][column];
                if (cell.isMine() && cell.isCovered()) {
                    cell.toggleFlag();
                }
            }
        }
    }

    public boolean allSafeCellsRevealed() {
        for (int row = 0; row < rows; row++) {
            for (int column = 0; column < columns; column++) {
                Cell cell = cells[row][column];
                if (!cell.isMine() && !cell.isRevealed()) {
                    return false;
                }
            }
        }
        return true;
    }

    public int countFlaggedCells() {
        int flagged = 0;
        for (int row = 0; row < rows; row++) {
            for (int column = 0; column < columns; column++) {
                if (cells[row][column].isFlagged()) {
                    flagged++;
                }
            }
        }
        return flagged;
    }

    public List<Coordinate> getNeighbors(Coordinate coordinate) {
        Objects.requireNonNull(coordinate, "coordinate");
        if (!isInside(coordinate.row(), coordinate.column())) {
            throw new IndexOutOfBoundsException("坐标超出棋盘范围");
        }
        List<Coordinate> neighbors = new ArrayList<>(8);
        for (int[] offset : NEIGHBOR_OFFSETS) {
            int row = coordinate.row() + offset[0];
            int column = coordinate.column() + offset[1];
            if (isInside(row, column)) {
                neighbors.add(new Coordinate(row, column));
            }
        }
        return neighbors;
    }

    private int countAdjacentMines(int row, int column) {
        int count = 0;
        for (int[] offset : NEIGHBOR_OFFSETS) {
            int neighborRow = row + offset[0];
            int neighborColumn = column + offset[1];
            if (isInside(neighborRow, neighborColumn) && cells[neighborRow][neighborColumn].isMine()) {
                count++;
            }
        }
        return count;
    }

    private void requireMinesPlaced() {
        if (!minesPlaced) {
            throw new IllegalStateException("尚未布雷，首次合法翻开后才能操作棋盘");
        }
    }
}
