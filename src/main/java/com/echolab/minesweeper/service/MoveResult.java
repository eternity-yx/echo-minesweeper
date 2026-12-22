package com.echolab.minesweeper.service;

/**
 * 一次玩家操作的反馈。被规则拒绝的操作不会改变棋盘或计时状态。
 *
 * @param accepted 操作是否生效
 * @param message  展示给玩家的反馈
 */
public record MoveResult(boolean accepted, String message) {

    public static MoveResult accepted(String message) {
        return new MoveResult(true, message);
    }

    public static MoveResult rejected(String message) {
        return new MoveResult(false, message);
    }
}
