package com.echolab.minesweeper.view;

/**
 * 指令解析结果：成功时携带 Command，失败时携带可展示的友好提示。
 */
public record ParseResult(Command command, String errorMessage) {

    public ParseResult {
        if ((command == null) == (errorMessage == null)) {
            throw new IllegalArgumentException("解析结果必须且只能包含指令或错误信息之一");
        }
    }

    public static ParseResult success(Command command) {
        return new ParseResult(command, null);
    }

    public static ParseResult failure(String errorMessage) {
        return new ParseResult(null, errorMessage);
    }

    public boolean isValid() {
        return command != null;
    }
}
