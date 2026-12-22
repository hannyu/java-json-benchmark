package com.github.fabienrenaud.jjb.provider;

import java.io.IOException;
import java.io.OutputStream;
import java.io.Reader;

/** Holds the compiled SJF4J binders for one benchmark model. */
public final class Sjf4jProvider<T> {
    public interface StreamBinder<T> {

        T read(byte[] input) throws IOException;
        void write(T value, OutputStream output) throws IOException;
    }

    public interface ReaderBinder<T> {

        T read(Reader input) throws IOException;
        String write(T value) throws IOException;
    }
    private final StreamBinder<T> simple;
    private final StreamBinder<T> jackson3;
    private final StreamBinder<T> fastjson2;
    private final ReaderBinder<T> gson;
    public Sjf4jProvider(
            StreamBinder<T> simple, StreamBinder<T> jackson3,
                         StreamBinder<T> fastjson2, ReaderBinder<T> gson) {
        this.simple = simple;
        this.jackson3 = jackson3;
        this.fastjson2 = fastjson2;
        this.gson = gson;
    }
    public StreamBinder<T> simple() {
        return simple;
    }

    public StreamBinder<T> jackson3() {
        return jackson3;
    }

    public StreamBinder<T> fastjson2() {
        return fastjson2;
    }

    public ReaderBinder<T> gson() {
        return gson;
    }
}
