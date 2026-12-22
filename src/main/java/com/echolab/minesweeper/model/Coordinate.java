package com.echolab.minesweeper.model;

/**
 * 棋盘内部使用的零基坐标。
 *
 * @param row    行下标，从 0 开始
 * @param column 列下标，从 0 开始
 */
public record Coordinate(int row, int column) {

    public Coordinate {
        if (row < 0 || column < 0) {
            throw new IllegalArgumentException("内部坐标不能为负数");
        }
    }

    public int oneBasedRow() {
        return row + 1;
    }

    public int oneBasedColumn() {
        return column + 1;
    }
}
