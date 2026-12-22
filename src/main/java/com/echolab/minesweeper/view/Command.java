package com.echolab.minesweeper.view;

import java.util.Objects;

/**
 * 已通过语法解析的指令。只有 OPEN 与 FLAG 携带玩家输入的一基坐标。
 */
public record Command(CommandType type, Integer row, Integer column) {

    public Command {
        Objects.requireNonNull(type, "type");
        boolean needsCoordinates = type == CommandType.OPEN || type == CommandType.FLAG;
        boolean hasCoordinates = row != null && column != null;
        if (needsCoordinates != hasCoordinates || (row == null) != (column == null)) {
            throw new IllegalArgumentException("指令类型与坐标参数不匹配");
        }
    }

    public static Command move(CommandType type, int row, int column) {
        return new Command(type, row, column);
    }

    public static Command action(CommandType type) {
        return new Command(type, null, null);
    }
}
