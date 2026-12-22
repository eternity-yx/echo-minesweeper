package com.echolab.minesweeper;

import com.echolab.minesweeper.app.ConsoleApplication;
import com.echolab.minesweeper.app.LaunchOptions;
import com.echolab.minesweeper.view.InputReader;
import java.io.Console;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.io.PrintWriter;
import java.nio.charset.Charset;
import java.util.Random;

/**
 * 程序入口：只负责装配控制台输入输出、随机数与时钟，然后交给应用层运行。
 */
public final class Main {

    private Main() {
    }

    public static void main(String[] args) {
        // 交互终端可能使用 GBK 等本地字符集；优先与 JVM 控制台字符集保持一致，重定向时沿用默认字符集。
        Console console = System.console();
        Charset charset = console != null ? console.charset() : Charset.defaultCharset();
        PrintWriter writer = new PrintWriter(new OutputStreamWriter(System.out, charset), true);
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
        InputReader input = new InputReader(new InputStreamReader(System.in, charset));
        new ConsoleApplication(input, writer, new Random(), System::nanoTime, ansiEnabled).run();
    }
}
