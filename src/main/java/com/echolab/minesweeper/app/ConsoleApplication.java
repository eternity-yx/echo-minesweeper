package com.echolab.minesweeper.app;

import com.echolab.minesweeper.model.Difficulty;
import com.echolab.minesweeper.service.MinesweeperGame;
import com.echolab.minesweeper.service.MoveResult;
import com.echolab.minesweeper.util.TextNormalizer;
import com.echolab.minesweeper.view.Command;
import com.echolab.minesweeper.view.CommandParser;
import com.echolab.minesweeper.view.ConsoleView;
import com.echolab.minesweeper.view.InputReader;
import com.echolab.minesweeper.view.ParseResult;
import java.io.PrintWriter;
import java.util.Locale;
import java.util.Objects;
import java.util.Optional;
import java.util.Random;
import java.util.function.LongSupplier;

/**
 * 控制台应用编排层：负责菜单、对局循环、指令分派和退出，不承载棋盘规则或文本排版细节。
 */
public final class ConsoleApplication {

    @FunctionalInterface
    interface GameFactory {
        MinesweeperGame create(Difficulty difficulty);
    }

    private final InputReader input;
    private final ConsoleView view;
    private final GameFactory gameFactory;
    private final CommandParser parser = new CommandParser();

    public ConsoleApplication(InputReader input, PrintWriter writer, Random random,
                              LongSupplier ticker, boolean ansiEnabled) {
        Objects.requireNonNull(random, "random");
        Objects.requireNonNull(ticker, "ticker");
        this.input = Objects.requireNonNull(input, "input");
        this.view = new ConsoleView(writer, ansiEnabled);
        this.gameFactory = difficulty -> new MinesweeperGame(difficulty, random, ticker);
    }

    ConsoleApplication(InputReader input, PrintWriter writer, GameFactory gameFactory, boolean ansiEnabled) {
        this.input = Objects.requireNonNull(input, "input");
        this.gameFactory = Objects.requireNonNull(gameFactory, "gameFactory");
        this.view = new ConsoleView(writer, ansiEnabled);
    }

    /**
     * 运行到玩家退出或输入流结束。所有输入异常都在解析层转化为消息，循环本身不会因非法文本中断。
     */
    public void run() {
        view.showWelcome();
        while (true) {
            Difficulty difficulty = chooseDifficulty();
            if (difficulty == null) {
                view.showFarewell();
                return;
            }
            if (!playSession(difficulty)) {
                view.showFarewell();
                return;
            }
        }
    }

    /**
     * @return 选中的难度；玩家退出或 EOF 时返回 null
     */
    private Difficulty chooseDifficulty() {
        view.showDifficultyMenu();
        while (true) {
            view.promptDifficulty();
            Optional<String> line = input.readLine();
            if (line.isEmpty()) {
                view.showMessage("输入已结束，游戏安全退出。");
                return null;
            }
            String choice = TextNormalizer.stripWhitespace(line.get()).toLowerCase(Locale.ROOT);
            switch (choice) {
                case "1" -> {
                    return Difficulty.BEGINNER;
                }
                case "2" -> {
                    return Difficulty.INTERMEDIATE;
                }
                case "3" -> {
                    return Difficulty.EXPERT;
                }
                case "q", "quit", "exit" -> {
                    return null;
                }
                default -> view.showMessage("无效的难度编号，请输入 1、2、3 或 q。");
            }
        }
    }

    /**
     * @return true 表示返回难度菜单；false 表示退出程序
     */
    private boolean playSession(Difficulty difficulty) {
        MinesweeperGame game = gameFactory.create(difficulty);
        view.renderGame(game, String.format("新对局已开始（%s）。首次有效翻开一定安全，祝你好运！",
                difficulty.displayName()));

        while (true) {
            view.promptAction(game);
            Optional<String> line = input.readLine();
            if (line.isEmpty()) {
                view.showMessage("输入已结束，游戏安全退出。");
                return false;
            }
            ParseResult parsed = parser.parse(line.get());
            if (!parsed.isValid()) {
                view.showMessage(parsed.errorMessage());
                continue;
            }
            Command command = parsed.command();
            switch (command.type()) {
                case OPEN -> handleMove(game, game.open(command.row(), command.column()));
                case FLAG -> handleMove(game, game.toggleFlag(command.row(), command.column()));
                case HELP -> view.showHelp();
                case RESTART -> {
                    game = gameFactory.create(difficulty);
                    view.renderGame(game, String.format("已重新开始（%s）。首次有效翻开一定安全，祝你好运！",
                            difficulty.displayName()));
                }
                case MENU -> {
                    return true;
                }
                case QUIT -> {
                    return false;
                }
                default -> throw new IllegalStateException("未处理的指令类型：" + command.type());
            }
        }
    }

    private void handleMove(MinesweeperGame game, MoveResult result) {
        if (result.accepted()) {
            view.renderGame(game, result.message());
        } else {
            view.showMessage(result.message());
        }
    }
}
