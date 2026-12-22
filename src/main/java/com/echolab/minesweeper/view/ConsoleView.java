package com.echolab.minesweeper.view;

import com.echolab.minesweeper.model.Board;
import com.echolab.minesweeper.model.Difficulty;
import com.echolab.minesweeper.model.GameStatus;
import com.echolab.minesweeper.service.MinesweeperGame;
import com.echolab.minesweeper.util.Ansi;
import java.io.PrintWriter;
import java.util.Objects;

/**
 * 控制台视图：集中管理标题、棋盘、状态栏、提示语与清屏等所有输出格式。
 */
public final class ConsoleView {

    private static final String DIVIDER = "============================================================";

    private final PrintWriter writer;
    private final BoardRenderer renderer;
    private final boolean ansiEnabled;

    public ConsoleView(PrintWriter writer, boolean ansiEnabled) {
        this.writer = Objects.requireNonNull(writer, "writer");
        this.ansiEnabled = ansiEnabled;
        this.renderer = new BoardRenderer(ansiEnabled);
    }

    public void showWelcome() {
        writer.println(DIVIDER);
        writer.println("  回声实验室 · Echo Minesweeper");
        writer.println("  控制台扫雷：在推理与运气之间，扫清每一颗雷。");
        writer.println(DIVIDER);
        writer.flush();
    }

    public void showDifficultyMenu() {
        writer.println();
        writer.println("请选择难度：");
        Difficulty[] levels = Difficulty.values();
        for (int index = 0; index < levels.length; index++) {
            Difficulty level = levels[index];
            writer.printf("  %d. %s —— %d × %d 棋盘，%d 颗雷%n",
                    index + 1, level.displayName(), level.rows(), level.columns(), level.mineCount());
        }
        writer.flush();
    }

    public void promptDifficulty() {
        prompt("请输入难度编号 [1-3]，或输入 q 退出：");
    }

    public void promptAction(MinesweeperGame game) {
        if (game.getStatus() == GameStatus.IN_PROGRESS) {
            prompt("请输入指令（输入 help 查看帮助）：");
        } else if (game.getStatus() == GameStatus.WON) {
            prompt("恭喜通关！输入 r 再来一局，m 更换难度，q 退出：");
        } else {
            prompt("本局已结束。输入 r 再来一局，m 更换难度，q 退出：");
        }
    }

    /**
     * 无论标题、颜色、图例还是结算信息，都通过同一个视图入口输出，保证每次有效操作后的界面一致。
     */
    public void renderGame(MinesweeperGame game, String message) {
        Objects.requireNonNull(game, "game");
        if (ansiEnabled) {
            writer.print(Ansi.CLEAR_SCREEN);
        }
        Board board = game.getBoard();
        for (String line : renderer.render(board, game.getStatus())) {
            writer.println(line);
        }
        writer.println(renderer.legend());
        writer.printf("难度：%s  |  插旗：%d / %d  |  用时：%d 秒%n",
                game.getDifficulty().displayName(), board.countFlaggedCells(), board.getMineCount(),
                game.getElapsedSeconds());
        if (message != null && !message.isBlank()) {
            writer.println();
            writer.println(message);
        }
        writer.flush();
    }

    public void showHelp() {
        writer.println();
        writer.println("可用指令（行、列均从 1 开始，行列之间用空格分隔）：");
        writer.println("  open <行> <列>  / o <行> <列>       翻开格子，例如 open 3 4");
        writer.println("  flag <行> <列>  / f <行> <列>       插旗或取消插旗，例如 flag 3 4");
        writer.println("  help / h / ?                       查看本帮助");
        writer.println("  restart / r                        放弃当前对局，以相同难度重新开始");
        writer.println("  menu / m                           返回难度选择菜单");
        writer.println("  quit / q                           退出游戏");
        writer.println("规则提示：首次有效翻开一定安全，计时从首次翻开开始；已翻开格不能插旗，插旗格需先取消旗帜才能翻开。");
        writer.println();
        writer.flush();
    }

    public void showMessage(String message) {
        writer.println(message);
        writer.flush();
    }

    public void showFarewell() {
        writer.println("感谢游玩，再见！");
        writer.flush();
    }

    private void prompt(String text) {
        writer.print(text);
        writer.flush();
    }
}
