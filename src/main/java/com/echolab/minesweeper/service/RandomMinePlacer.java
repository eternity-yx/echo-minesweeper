package com.echolab.minesweeper.service;

import com.echolab.minesweeper.model.Coordinate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Random;
import java.util.Set;

/**
 * 随机布雷器：首次有效翻开后，从首击格及其八邻域之外等概率抽取雷位。
 * 首击保护圈保证第一击绝不踩雷，并且总能触发空白级联，而不只是保证单格安全。
 */
public final class RandomMinePlacer implements MinePlacer {

    @Override
    public Set<Coordinate> place(int rows, int columns, int mineCount,
                                 Coordinate firstOpening, Random random) {
        Objects.requireNonNull(firstOpening, "firstOpening");
        Objects.requireNonNull(random, "random");
        if (rows < 1 || columns < 1 || mineCount < 0 || mineCount >= rows * columns) {
            throw new IllegalArgumentException("棋盘规格或雷数不合法");
        }
        if (!isInside(firstOpening, rows, columns)) {
            throw new IllegalArgumentException("首次翻开的坐标必须在棋盘内");
        }

        List<Coordinate> candidates = new ArrayList<>();
        for (int row = 0; row < rows; row++) {
            for (int column = 0; column < columns; column++) {
                if (!isInProtectionZone(row, column, firstOpening)) {
                    candidates.add(new Coordinate(row, column));
                }
            }
        }
        if (candidates.size() < mineCount) {
            throw new IllegalArgumentException("排除首击安全区后，可用格不足以布置全部地雷");
        }
        Collections.shuffle(candidates, random);
        return new HashSet<>(candidates.subList(0, mineCount));
    }

    private static boolean isInProtectionZone(int row, int column, Coordinate firstOpening) {
        return Math.abs(row - firstOpening.row()) <= 1
                && Math.abs(column - firstOpening.column()) <= 1;
    }

    private static boolean isInside(Coordinate coordinate, int rows, int columns) {
        return coordinate.row() < rows && coordinate.column() < columns;
    }
}
