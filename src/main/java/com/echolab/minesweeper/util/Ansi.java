package com.echolab.minesweeper.util;

/**
 * ANSI 转义序列常量。是否启用由视图层决定，本类不保存全局可变状态。
 */
public final class Ansi {

    public static final String RESET = "\u001B[0m";
    public static final String BRIGHT_BLACK = "\u001B[90m";
    public static final String BRIGHT_RED = "\u001B[91m";
    public static final String BRIGHT_GREEN = "\u001B[92m";
    public static final String BRIGHT_YELLOW = "\u001B[93m";
    public static final String BRIGHT_BLUE = "\u001B[94m";
    public static final String BRIGHT_MAGENTA = "\u001B[95m";
    public static final String BRIGHT_CYAN = "\u001B[96m";
    public static final String BRIGHT_WHITE = "\u001B[97m";
    public static final String CLEAR_SCREEN = "\u001B[H\u001B[2J";

    private Ansi() {
    }

    public static String style(String text, String color, boolean enabled) {
        if (!enabled) {
            return text;
        }
        return color + text + RESET;
    }
}
