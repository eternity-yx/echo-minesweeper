package com.echolab.minesweeper.view;

import com.echolab.minesweeper.util.TextNormalizer;
import java.util.Locale;

/**
 * 将一行原始文本解析为指令；任何非法语法都被转换为解析失败结果，不向调用方抛出输入异常。
 */
public final class CommandParser {

    private static final String TOKEN_SEPARATOR = "[\\s\\p{Z}]+";

    public ParseResult parse(String rawInput) {
        if (rawInput == null) {
            return ParseResult.failure("没有读到输入。请输入指令，或输入 help 查看帮助。");
        }
        // String.strip() 不识别 NBSP 等 SpaceChar；而分词正则把它们当分隔符，只 strip 可能得到空 tokens。
        String input = TextNormalizer.stripWhitespace(rawInput);
        if (input.isEmpty()) {
            return ParseResult.failure("输入不能为空。请输入 help 查看可用指令。");
        }
        String[] tokens = input.split(TOKEN_SEPARATOR);
        if (tokens.length == 0 || tokens[0].isEmpty()) {
            return ParseResult.failure("输入不能为空。请输入 help 查看可用指令。");
        }
        String keyword = tokens[0].toLowerCase(Locale.ROOT);
        return switch (keyword) {
            case "open", "o" -> parseCoordinates(CommandType.OPEN, tokens, keyword);
            case "flag", "f" -> parseCoordinates(CommandType.FLAG, tokens, keyword);
            case "help", "h", "?" -> noArgument(CommandType.HELP, tokens, keyword);
            case "restart", "r" -> noArgument(CommandType.RESTART, tokens, keyword);
            case "menu", "m" -> noArgument(CommandType.MENU, tokens, keyword);
            case "quit", "q", "exit" -> noArgument(CommandType.QUIT, tokens, keyword);
            default -> ParseResult.failure(String.format(
                    "无法识别指令“%s”。请输入 help 查看可用指令。", tokens[0]));
        };
    }

    private ParseResult noArgument(CommandType type, String[] tokens, String keyword) {
        if (tokens.length != 1) {
            return ParseResult.failure(String.format("指令“%s”不接受额外参数。", keyword));
        }
        return ParseResult.success(Command.action(type));
    }

    private ParseResult parseCoordinates(CommandType type, String[] tokens, String keyword) {
        String syntax = type == CommandType.OPEN ? "open <行> <列>" : "flag <行> <列>";
        String example = type == CommandType.OPEN ? "open 3 4" : "flag 3 4";
        if (tokens.length < 3) {
            return ParseResult.failure(String.format(
                    "指令“%s”缺少参数。格式：%s，例如 %s。", keyword, syntax, example));
        }
        if (tokens.length > 3) {
            return ParseResult.failure(String.format(
                    "指令“%s”的参数过多。格式：%s，例如 %s。", keyword, syntax, example));
        }
        int row;
        int column;
        try {
            row = Integer.parseInt(tokens[1]);
            column = Integer.parseInt(tokens[2]);
        } catch (NumberFormatException ex) {
            return ParseResult.failure(String.format(
                    "行号和列号必须是整数（不支持小数、字母或超出整数范围的数值）。格式：%s，例如 %s。",
                    syntax, example));
        }
        return ParseResult.success(Command.move(type, row, column));
    }
}
