package com.echolab.minesweeper.util;

import java.util.Objects;

/**
 * 文本边界处理工具，统一覆盖 Character.isWhitespace 与 Character.isSpaceChar。
 * 例如 NBSP(U+00A0)、U+2007、U+202F 属于 Unicode Zs 空格但不是 Java 的 isWhitespace。
 */
public final class TextNormalizer {

    private TextNormalizer() {
    }

    /**
     * 去除首尾所有 Unicode 空白/空格字符，不修改内部字符。
     */
    public static String stripWhitespace(String value) {
        Objects.requireNonNull(value, "value");
        int start = 0;
        int end = value.length();
        while (start < end) {
            int codePoint = value.codePointAt(start);
            if (!isUnicodeSpace(codePoint)) {
                break;
            }
            start += Character.charCount(codePoint);
        }
        while (end > start) {
            int codePoint = value.codePointBefore(end);
            if (!isUnicodeSpace(codePoint)) {
                break;
            }
            end -= Character.charCount(codePoint);
        }
        return value.substring(start, end);
    }

    /**
     * 判断单个码点是否为空白：既包括 ASCII/Java whitespace，也包括 NBSP 等 SpaceChar。
     */
    public static boolean isUnicodeSpace(int codePoint) {
        return Character.isWhitespace(codePoint) || Character.isSpaceChar(codePoint);
    }
}
