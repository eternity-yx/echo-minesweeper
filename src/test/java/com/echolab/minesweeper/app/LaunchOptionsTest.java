package com.echolab.minesweeper.app;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class LaunchOptionsTest {

    @Test
    void defaultsEnableColor() {
        LaunchOptions options = LaunchOptions.parse(new String[0]);
        assertTrue(options.colorEnabled());
        assertFalse(options.helpRequested());
    }

    @Test
    void recognizesNoColorHelpAndLastColorFlagWins() {
        assertFalse(LaunchOptions.parse(new String[]{"--no-color"}).colorEnabled());
        assertTrue(LaunchOptions.parse(new String[]{"--help"}).helpRequested());
        assertTrue(LaunchOptions.parse(new String[]{"-h"}).helpRequested());
        assertTrue(LaunchOptions.parse(new String[]{"--no-color", "--color"}).colorEnabled());
    }

    @Test
    void unknownOrNullArgumentsAreRejectedWithHelpfulMessage() {
        IllegalArgumentException unknown = assertThrows(IllegalArgumentException.class,
                () -> LaunchOptions.parse(new String[]{"--bogus"}));
        assertTrue(unknown.getMessage().contains("--bogus"));
        assertThrows(IllegalArgumentException.class, () -> LaunchOptions.parse(new String[]{null}));
        assertTrue(LaunchOptions.usage().contains("--no-color"));
    }
}
