package com.echolab.minesweeper.model;

/**
 * 单个格子。状态只能通过 {@link Board} 的受控操作改变，避免外部破坏棋盘约束。
 */
public final class Cell {

    private CellState state = CellState.COVERED;
    private boolean mine;
    private int adjacentMines;

    public CellState getState() {
        return state;
    }

    public boolean isMine() {
        return mine;
    }

    public int getAdjacentMines() {
        return adjacentMines;
    }

    public boolean isCovered() {
        return state == CellState.COVERED;
    }

    public boolean isFlagged() {
        return state == CellState.FLAGGED;
    }

    public boolean isRevealed() {
        return state == CellState.REVEALED;
    }

    void placeMine() {
        if (mine) {
            throw new IllegalStateException("同一格不能重复布雷");
        }
        mine = true;
    }

    void setAdjacentMines(int count) {
        if (count < 0 || count > 8) {
            throw new IllegalArgumentException("相邻雷数必须在 0 到 8 之间");
        }
        adjacentMines = count;
    }

    void reveal() {
        if (state != CellState.COVERED) {
            throw new IllegalStateException("只有未翻开且未插旗的格子可以翻开");
        }
        state = CellState.REVEALED;
    }

    void forceRevealMine() {
        if (!mine) {
            throw new IllegalStateException("只有地雷格可以在结算时强制揭示");
        }
        state = CellState.REVEALED;
    }

    void toggleFlag() {
        if (state == CellState.REVEALED) {
            throw new IllegalStateException("已翻开的格子不能插旗");
        }
        state = state == CellState.FLAGGED ? CellState.COVERED : CellState.FLAGGED;
    }
}
