package com.echolab.minesweeper;

import com.echolab.minesweeper.app.ConsoleApplication;
import com.echolab.minesweeper.app.LaunchOptions;
import com.echolab.minesweeper.view.InputReader;
import java.io.Console;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.io.PrintWriter;
import java.nio.charset.Charset;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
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
        Charset charset = selectCharset(console);
        PrintWriter writer = new PrintWriter(new OutputStreamWriter(System.out, charset), true);
        LaunchOptions options;
        try {
            options = LaunchOptions.parse(args);
        } catch (IllegalArgumentException ex) {
            PrintWriter errorWriter = new PrintWriter(new OutputStreamWriter(System.err, charset), true);
            errorWriter.println("启动参数错误：" + ex.getMessage());
            errorWriter.println(LaunchOptions.usage());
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

    /**
     * JDK 22–24 的 System.console() 在 I/O 重定向时也可能非 null，应通过 JDK 22 新增的
     * Console.isTerminal() 判断是否真是交互终端；项目以 Java 17 编译，故用反射做跨版本兼容。
     */
    static Charset selectCharset(Console console) {
        if (console == null) {
            return Charset.defaultCharset();
        }
        if (isTerminal(console)) {
            return console.charset();
        }
        return Charset.defaultCharset();
    }

    private static boolean isTerminal(Console console) {
        try {
            Method method = Console.class.getMethod("isTerminal");
            return (Boolean) method.invoke(console);
        } catch (NoSuchMethodException ex) {
            // JDK 17–21：System.console() 仅在存在真实控制台时非 null。
            return true;
        } catch (IllegalAccessException | InvocationTargetException | RuntimeException ex) {
            // 无法判断时沿用历史行为，避免破坏旧 JDK 的终端字符集兼容。
            return true;
        }
    }
}
