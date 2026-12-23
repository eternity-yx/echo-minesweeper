package com.echolab.minesweeper.service;

import com.echolab.minesweeper.model.Board;
import com.echolab.minesweeper.model.Cell;
import com.echolab.minesweeper.model.Coordinate;
import com.echolab.minesweeper.model.Difficulty;
import com.echolab.minesweeper.model.GameStatus;
import java.util.Objects;
import java.util.Random;
import java.util.Set;
import java.util.function.LongSupplier;

/**
 * 一局扫雷的用例编排：校验玩家动作，驱动延迟布雷、胜负结算与计时。
 */
public final class MinesweeperGame {

    private static final long NANOS_PER_SECOND = 1_000_000_000L;

    private final Difficulty difficulty;
    private final Board board;
    private final MinePlacer minePlacer;
    private final Random random;
    private final LongSupplier ticker;

    private GameStatus status = GameStatus.IN_PROGRESS;
    // 不能用负数/特殊 long 值当哨兵：LongSupplier 或 System.nanoTime() 的取值域是整个 long。
    private boolean timerStarted;
    private boolean timerFinished;
    private long startedAtNanos;
    private long finishedAtNanos;

    public MinesweeperGame(Difficulty difficulty, Random random, LongSupplier ticker) {
        this(difficulty, new RandomMinePlacer(), random, ticker);
    }

    /**
     * 允许注入布雷策略与单调时钟，便于测试确定性场景；生产入口使用三参数构造器。
     */
    public MinesweeperGame(Difficulty difficulty, MinePlacer minePlacer, Random random, LongSupplier ticker) {
        this.difficulty = Objects.requireNonNull(difficulty, "difficulty");
        this.minePlacer = Objects.requireNonNull(minePlacer, "minePlacer");
        this.random = Objects.requireNonNull(random, "random");
        this.ticker = Objects.requireNonNull(ticker, "ticker");
        this.board = new Board(difficulty.rows(), difficulty.columns(), difficulty.mineCount());
    }

    public Difficulty getDifficulty() {
        return difficulty;
    }

    public Board getBoard() {
        return board;
    }

    public GameStatus getStatus() {
        return status;
    }

    public boolean isInProgress() {
        return status == GameStatus.IN_PROGRESS;
    }

    /**
     * 返回已经过的整秒数。首次合法翻开才开始计时，胜负确定后停止。
     */
    public long getElapsedSeconds() {
        if (!timerStarted) {
            return 0L;
        }
        long endNanos = timerFinished ? finishedAtNanos : ticker.getAsLong();
        long elapsedNanos = Math.max(0L, endNanos - startedAtNanos);
        return elapsedNanos / NANOS_PER_SECOND;
    }

    /**
     * 翻开一个格子。首次有效翻开时才动态布雷，且首击格及八邻域一定无雷。
     */
    public MoveResult open(int oneBasedRow, int oneBasedColumn) {
        if (!isInProgress()) {
            return MoveResult.rejected("本局已经结束，请选择再来一局、更换难度或退出游戏。");
        }
        if (!isInside(oneBasedRow, oneBasedColumn)) {
            return outOfBounds();
        }

        Coordinate coordinate = new Coordinate(oneBasedRow - 1, oneBasedColumn - 1);
        Cell cell = board.cellAt(coordinate);
        if (cell.isFlagged()) {
            return MoveResult.rejected(String.format(
                    "(%d, %d) 已插旗，格子被锁定；请先用 flag %d %d 取消旗帜。",
                    oneBasedRow, oneBasedColumn, oneBasedRow, oneBasedColumn));
        }
        if (cell.isRevealed()) {
            return MoveResult.rejected(String.format("(%d, %d) 已经翻开，无需重复操作。", oneBasedRow, oneBasedColumn));
        }

        if (!board.areMinesPlaced()) {
            Set<Coordinate> mines = minePlacer.place(
                    board.getRows(), board.getColumns(), board.getMineCount(), coordinate, random);
            if (mines == null || violatesFirstClickProtection(mines, coordinate)) {
                throw new IllegalStateException("布雷策略违反了首击安全约束：首击格及八邻域必须全部无雷");
            }
            board.placeMines(mines);
        }
        if (!timerStarted) {
            startedAtNanos = ticker.getAsLong();
            timerStarted = true;
        }

        board.revealFrom(coordinate);
        if (cell.isMine()) {
            status = GameStatus.LOST;
            finishedAtNanos = ticker.getAsLong();
            timerFinished = true;
            board.revealAllMines();
            return MoveResult.accepted("砰！你踩到了地雷，游戏结束。");
        }
        if (board.allSafeCellsRevealed()) {
            status = GameStatus.WON;
            finishedAtNanos = ticker.getAsLong();
            timerFinished = true;
            board.flagRemainingMines();
            return MoveResult.accepted("太棒了！所有安全格均已翻开，你通关了！");
        }
        if (cell.getAdjacentMines() == 0) {
            return MoveResult.accepted(String.format(
                    "已翻开 (%d, %d)，空白区域已自动展开。", oneBasedRow, oneBasedColumn));
        }
        return MoveResult.accepted(String.format("已翻开 (%d, %d)。", oneBasedRow, oneBasedColumn));
    }

    /**
     * 在未翻开与插旗之间切换。旗帜只提供标记，不参与胜负判定。
     */
    public MoveResult toggleFlag(int oneBasedRow, int oneBasedColumn) {
        if (!isInProgress()) {
            return MoveResult.rejected("本局已经结束，请选择再来一局、更换难度或退出游戏。");
        }
        if (!isInside(oneBasedRow, oneBasedColumn)) {
            return outOfBounds();
        }

        Coordinate coordinate = new Coordinate(oneBasedRow - 1, oneBasedColumn - 1);
        Cell cell = board.cellAt(coordinate);
        if (cell.isRevealed()) {
            return MoveResult.rejected(String.format(
                    "(%d, %d) 已经翻开，不能插旗或修改旗帜。", oneBasedRow, oneBasedColumn));
        }
        board.toggleFlag(coordinate);
        if (cell.isFlagged()) {
            return MoveResult.accepted(String.format("已在 (%d, %d) 插旗。", oneBasedRow, oneBasedColumn));
        }
        return MoveResult.accepted(String.format("已取消 (%d, %d) 的旗帜。", oneBasedRow, oneBasedColumn));
    }

    private boolean isInside(int oneBasedRow, int oneBasedColumn) {
        return oneBasedRow >= 1 && oneBasedRow <= board.getRows()
                && oneBasedColumn >= 1 && oneBasedColumn <= board.getColumns();
    }

    private static boolean violatesFirstClickProtection(Set<Coordinate> mines, Coordinate firstOpening) {
        for (Coordinate mine : mines) {
            if (mine == null) {
                return true;
            }
            if (Math.abs(mine.row() - firstOpening.row()) <= 1
                    && Math.abs(mine.column() - firstOpening.column()) <= 1) {
                return true;
            }
        }
        return false;
    }

    private MoveResult outOfBounds() {
        return MoveResult.rejected(String.format(
                "坐标超出范围：行号应为 1~%d，列号应为 1~%d。", board.getRows(), board.getColumns()));
    }
}
