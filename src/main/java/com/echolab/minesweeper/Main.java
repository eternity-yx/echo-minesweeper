package com.echolab.minesweeper;

import com.echolab.minesweeper.app.ConsoleApplication;
import com.echolab.minesweeper.app.LaunchOptions;
import com.echolab.minesweeper.view.InputReader;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.util.Random;

/**
 * 程序入口：只负责装配控制台输入输出、随机数与时钟，然后交给应用层运行。
 */
public final class Main {

    private Main() {
    }

    public static void main(String[] args) {
        PrintWriter writer = new PrintWriter(System.out, true);
        LaunchOptions options;
        try {
            options = LaunchOptions.parse(args);
        } catch (IllegalArgumentException ex) {
            System.err.println("启动参数错误：" + ex.getMessage());
            System.err.println(LaunchOptions.usage());
            System.exit(2);
            return;
        }
        if (options.helpRequested()) {
            writer.println(LaunchOptions.usage());
            return;
        }
        String noColor = System.getenv("NO_COLOR");
        boolean ansiEnabled = options.colorEnabled() && (noColor == null || noColor.isEmpty());
        InputReader input = new InputReader(new InputStreamReader(System.in));
        new ConsoleApplication(input, writer, new Random(), System::nanoTime, ansiEnabled).run();
    }
}
