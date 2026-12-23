package com.echolab.minesweeper;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.nio.charset.Charset;
import org.junit.jupiter.api.Test;

class MainTest {

    @Test
    void nullConsoleUsesDefaultCharsetForRedirectedIo() {
        assertEquals(Charset.defaultCharset(), Main.selectCharset(null));
    }
}
