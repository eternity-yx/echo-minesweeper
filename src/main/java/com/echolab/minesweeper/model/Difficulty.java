package com.echolab.minesweeper.model;

/**
 * 内置难度及对应的棋盘规格。
 */
public enum Difficulty {
    BEGINNER("初级", 9, 9, 10),
    INTERMEDIATE("中级", 16, 16, 40),
    EXPERT("高级", 16, 30, 99);

    private final String displayName;
    private final int rows;
    private final int columns;
    private final int mineCount;

    Difficulty(String displayName, int rows, int columns, int mineCount) {
        this.displayName = displayName;
        this.rows = rows;
        this.columns = columns;
        this.mineCount = mineCount;
    }

    public String displayName() {
        return displayName;
    }

    public int rows() {
        return rows;
    }

    public int columns() {
        return columns;
    }

    public int mineCount() {
        return mineCount;
    }
}
