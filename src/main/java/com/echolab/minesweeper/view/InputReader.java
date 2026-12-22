package com.echolab.minesweeper.view;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.Reader;
import java.util.Objects;
import java.util.Optional;

/**
 * 按行读取控制台输入。到达 EOF 或读取失败时返回空 Optional，由上层优雅退出。
 */
public final class InputReader {

    private final BufferedReader reader;

    public InputReader(Reader source) {
        this.reader = new BufferedReader(Objects.requireNonNull(source, "source"));
    }

    public Optional<String> readLine() {
        try {
            return Optional.ofNullable(reader.readLine());
        } catch (IOException ex) {
            return Optional.empty();
        }
    }
}
