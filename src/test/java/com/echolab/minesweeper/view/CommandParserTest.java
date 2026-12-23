package com.echolab.minesweeper.view;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

class CommandParserTest {

    private final CommandParser parser = new CommandParser();

    @ParameterizedTest
    @CsvSource({
            "open 3 4, OPEN, 3, 4",
            "o 1 9, OPEN, 1, 9",
            "OPEN 16 30, OPEN, 16, 30",
            "  open   7   2  , OPEN, 7, 2",
            "flag 5 6, FLAG, 5, 6",
            "f 2 8, FLAG, 2, 8",
            "Flag 9 1, FLAG, 9, 1",
            "open -3 -4, OPEN, -3, -4",
            "open 0 +2, OPEN, 0, 2"
    })
    void parsesMoveCommandsAndAliases(String raw, CommandType type, int row, int column) {
        ParseResult result = parser.parse(raw);
        assertTrue(result.isValid());
        assertEquals(type, result.command().type());
        assertEquals(row, result.command().row());
        assertEquals(column, result.command().column());
        assertNull(result.errorMessage());
    }

    @ParameterizedTest
    @CsvSource({
            "help, HELP", "h, HELP", "?, HELP",
            "restart, RESTART", "r, RESTART",
            "menu, MENU", "m, MENU",
            "quit, QUIT", "q, QUIT", "exit, QUIT"
    })
    void parsesActionCommands(String raw, CommandType type) {
        ParseResult result = parser.parse(raw);
        assertTrue(result.isValid());
        assertEquals(type, result.command().type());
        assertNull(result.command().row());
        assertNull(result.command().column());
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "", "   ", "\t", "\u3000\u3000",
            "fly 1 2", "openx 1 2", "opened",
            "open", "open 1", "flag", "flag 2",
            "open 1 2 3", "flag 1 2 3",
            "open a b", "open 1 x", "open two 3", "flag 1 2.0", "flag 1.5 2",
            "open 999999999999999999999 1", "flag 1 -999999999999999999999",
            "open 1 2 3 4 5", "help please", "quit now"
    })
    void malformedInputNeverThrowsAndReturnsFriendlyFailure(String raw) {
        ParseResult result = parser.parse(raw);
        assertFalse(result.isValid());
        assertNull(result.command());
        assertTrue(result.errorMessage() != null && !result.errorMessage().isBlank());
    }

    @Test
    void nullInputIsHandledAsFailure() {
        ParseResult result = parser.parse(null);
        assertFalse(result.isValid());
        assertTrue(result.errorMessage().contains("没有读到输入"));
    }

    @Test
    void errorMessagesExplainTheFixForTypicalMistakes() {
        assertTrue(parser.parse("oops").errorMessage().contains("help"));
        assertTrue(parser.parse("open").errorMessage().contains("缺少参数"));
        assertTrue(parser.parse("open 1 2 3").errorMessage().contains("参数过多"));
        assertTrue(parser.parse("open a 2").errorMessage().contains("必须是整数"));
        assertTrue(parser.parse("help me").errorMessage().contains("不接受额外参数"));
    }

    @Test
    void unicodeWhitespaceBetweenTokensIsAccepted() {
        ParseResult result = parser.parse("\u3000open\u30001\u30002\u3000");
        assertTrue(result.isValid());
        assertEquals(Command.move(CommandType.OPEN, 1, 2), result.command());
    }

    @ParameterizedTest
    @ValueSource(strings = {"\u00A0", "\u2007", "\u202F", " \u00A0\u202F ", "\t\u00A0\t"})
    void allUnicodeSpaceCharactersAreTreatedAsBlankWithoutCrashing(String raw) {
        ParseResult result = parser.parse(raw);
        assertFalse(result.isValid());
        assertTrue(result.errorMessage().contains("输入不能为空"));
    }

    @Test
    void nbspAndNarrowNoBreakSpaceCanSeparateOrSurroundTokens() {
        ParseResult open = parser.parse("\u00A0open\u00A01\u2007\u00A02\u202F");
        assertTrue(open.isValid());
        assertEquals(Command.move(CommandType.OPEN, 1, 2), open.command());

        ParseResult flag = parser.parse("\u202Ff\u00A03\u20074\u00A0");
        assertTrue(flag.isValid());
        assertEquals(Command.move(CommandType.FLAG, 3, 4), flag.command());
    }
}
