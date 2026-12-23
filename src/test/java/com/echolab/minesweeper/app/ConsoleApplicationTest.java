package com.echolab.minesweeper.app;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.echolab.minesweeper.model.Coordinate;
import com.echolab.minesweeper.model.Difficulty;
import com.echolab.minesweeper.service.MinesweeperGame;
import com.echolab.minesweeper.view.InputReader;
import java.io.PrintWriter;
import java.io.StringReader;
import java.io.StringWriter;
import java.util.Random;
import java.util.Set;
import org.junit.jupiter.api.Test;

class ConsoleApplicationTest {

    private static final Set<Coordinate> FIXED_MINES = Set.of(
            new Coordinate(6, 0), new Coordinate(6, 1), new Coordinate(6, 2),
            new Coordinate(6, 3), new Coordinate(6, 4),
            new Coordinate(8, 0), new Coordinate(8, 1), new Coordinate(8, 2),
            new Coordinate(8, 3), new Coordinate(8, 4));

    private record Session(String output) {
    }

    private static Session play(String script, boolean ansiEnabled, boolean fixedMines) {
        StringWriter buffer = new StringWriter();
        PrintWriter writer = new PrintWriter(buffer);
        InputReader input = new InputReader(new StringReader(script));
        if (fixedMines) {
            // 使用固定的初级雷区：只要避开雷格并翻开全部安全格即可在控制台演示通关。
            ConsoleApplication.GameFactory factory = difficulty -> new MinesweeperGame(difficulty,
                    (rows, columns, mineCount, firstOpening, random) -> FIXED_MINES,
                    new Random(0), System::nanoTime);
            new ConsoleApplication(input, writer, factory, ansiEnabled).run();
        } else {
            new ConsoleApplication(input, writer, new Random(2026), System::nanoTime, ansiEnabled).run();
        }
        writer.flush();
        return new Session(buffer.toString());
    }

    private static String lines(String... lines) {
        return String.join(System.lineSeparator(), lines) + System.lineSeparator();
    }

    @Test
    void invalidInputsAreHandledFriendlyAndDoNotCrashOrEmitAnsiWhenDisabled() {
        String script = lines(
                "", "   ", "\u00A0", "\u2007\u202F", "abc", "4", "\u00A0\u20071\u202F",
                "", "\u00A0", "\u2007 \u202F", "open", "open a 1", "open 1 2 3", "open 1 2.5", "open 2147483648 1",
                "open 0 1", "open 1 10", "open -1 1", "flag 0 0", "fly 1 2", "help me",
                "help", "open 1 1", "open 1 1", "flag 1 1", "q");

        Session session = play(script, false, false);

        assertTrue(session.output().contains("无效的难度编号"));
        assertTrue(session.output().contains("输入不能为空"));
        assertTrue(session.output().contains("无法识别指令“fly”"));
        assertTrue(session.output().contains("缺少参数"));
        assertTrue(session.output().contains("参数过多"));
        assertTrue(session.output().contains("必须是整数"));
        assertTrue(session.output().contains("超出范围"));
        assertTrue(session.output().contains("已翻开 (1, 1)"));
        assertTrue(session.output().contains("已经翻开"));
        assertTrue(session.output().contains("已经翻开，不能插旗"));
        assertTrue(session.output().contains("可用指令"));
        assertTrue(session.output().contains("用时：0 秒"));
        assertTrue(session.output().contains("感谢游玩，再见！"));
        assertFalse(session.output().contains("\u001B["), "关闭 ANSI 后输出应为纯文本");
    }

    @Test
    void fixedBoardCanBePlayedToVictoryWithOnlyConsoleInput() {
        StringBuilder script = new StringBuilder(lines("1", "open 1 1", "open 1 1"));
        for (int row = 1; row <= 9; row++) {
            for (int column = 1; column <= 9; column++) {
                if ((row == 1 && column == 1) || FIXED_MINES.contains(new Coordinate(row - 1, column - 1))) {
                    continue;
                }
                script.append("open ").append(row).append(' ').append(column).append(System.lineSeparator());
            }
        }
        script.append("q").append(System.lineSeparator());

        Session session = play(script.toString(), false, true);

        assertTrue(session.output().contains("太棒了！所有安全格均已翻开，你通关了！"));
        assertTrue(session.output().contains("恭喜通关！输入 r 再来一局"));
        assertTrue(session.output().contains("难度：初级  |  插旗：10 / 10"));
        assertTrue(session.output().contains("感谢游玩，再见！"));
    }

    @Test
    void losingShowsAllMinesLocksMovesAndSupportsRestartAndMenuCommands() {
        String script = lines(
                "1", "open 1 1", "open 9 1", "open 2 2", "flag 2 2",
                "r", "open 1 1", "m", "3", "q");

        Session session = play(script, false, true);

        assertTrue(session.output().contains("砰！你踩到了地雷，游戏结束。"));
        assertTrue(session.output().contains("本局已经结束，请选择再来一局、更换难度或退出游戏。"));
        assertTrue(session.output().contains("已重新开始（初级）"));
        assertTrue(session.output().contains("3. 高级 —— 16 × 30 棋盘，99 颗雷"));
        assertTrue(session.output().contains("感谢游玩，再见！"));
    }

    @Test
    void ansiModeEmitsColorAndClearSequencesOnlyWhileRendering() {
        Session colored = play(lines("1", "open 1 1", "quit"), true, true);

        assertTrue(colored.output().contains("\u001B[H\u001B[2J"));
        assertTrue(colored.output().contains("\u001B[90m#"));
        assertTrue(colored.output().contains("\u001B[94m1\u001B[0m"), "数字 1 应以亮蓝色渲染");
        assertTrue(colored.output().contains("\u001B[0m"));
        assertTrue(colored.output().contains("感谢游玩，再见！"));
    }

    @Test
    void quitAtMenuAndEndOfInputBothExitGracefully() {
        Session quit = play(lines("q"), false, false);
        assertTrue(quit.output().contains("请选择难度"));
        assertTrue(quit.output().contains("感谢游玩，再见！"));
        assertFalse(quit.output().contains("新对局"));

        Session eofAtMenu = play("", false, false);
        assertTrue(eofAtMenu.output().contains("输入已结束，游戏安全退出。"));
        assertTrue(eofAtMenu.output().contains("感谢游玩，再见！"));

        Session eofInGame = play(lines("1", "open 1 1"), false, false);
        assertTrue(eofInGame.output().contains("输入已结束，游戏安全退出。"));
        assertTrue(eofInGame.output().contains("感谢游玩，再见！"));
    }

    @Test
    void restartAndMenuKeepUsingSelectedDifficultyWhenNotChanged() {
        Session session = play(lines("2", "restart", "r", "m", "not-a-number", "quit"), false, false);

        assertEquals(3, countOccurrences(session.output(), "新对局已开始（中级）") + countOccurrences(session.output(), "已重新开始（中级）"));
        assertTrue(session.output().contains("无效的难度编号"));
        assertTrue(session.output().contains("感谢游玩，再见！"));
    }

    private static int countOccurrences(String text, String needle) {
        int count = 0;
        int from = 0;
        while ((from = text.indexOf(needle, from)) >= 0) {
            count++;
            from += needle.length();
        }
        return count;
    }
}
