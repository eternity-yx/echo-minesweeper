package com.echolab.minesweeper.app;

import java.util.Objects;

/**
 * 解析启动参数。ANSI 默认开启；NO_COLOR 环境变量的处理留在 Main，便于这里保持纯函数。
 */
public record LaunchOptions(boolean colorEnabled, boolean helpRequested) {

    public static LaunchOptions parse(String[] args) {
        boolean colorEnabled = true;
        boolean helpRequested = false;
        if (args != null) {
            for (String arg : args) {
                if (Objects.isNull(arg)) {
                    throw new IllegalArgumentException("启动参数不能为空值");
                }
                switch (arg) {
                    case "--no-color" -> colorEnabled = false;
                    case "--color" -> colorEnabled = true;
                    case "--help", "-h" -> helpRequested = true;
                    default -> throw new IllegalArgumentException("未知启动参数：" + arg);
                }
            }
        }
        return new LaunchOptions(colorEnabled, helpRequested);
    }

    public static String usage() {
        return String.join(System.lineSeparator(),
                "用法：java -jar target/echo-minesweeper-1.0.0.jar [选项]",
                "  --no-color   关闭 ANSI 数字颜色与清屏（等价于设置非空环境变量 NO_COLOR）",
                "  --color      启用 ANSI 颜色与清屏（默认行为）",
                "  --help, -h   显示本帮助");
    }
}
