package com.echolab.minesweeper.service;

import com.echolab.minesweeper.model.Coordinate;
import java.util.Random;
import java.util.Set;

/**
 * 布雷策略抽象，便于替换算法或在测试中注入固定雷区。
 */
@FunctionalInterface
public interface MinePlacer {

    /**
     * 为首次翻开生成雷区。实现必须返回恰好 {@code mineCount} 个互不重复的棋盘内坐标，
     * 并且不得在首击格及其八邻域（切比雪夫距离 ≤ 1）布雷，保证首击必为空白格。
     */
    Set<Coordinate> place(int rows, int columns, int mineCount, Coordinate firstOpening, Random random);
}
