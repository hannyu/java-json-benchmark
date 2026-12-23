package com.github.fabienrenaud.jjb.provider;

import com.github.fabienrenaud.jjb.model.Users;
import org.junit.Test;

import java.io.ByteArrayOutputStream;
import java.io.IOException;

import static org.junit.Assert.assertEquals;

public class JacksonOutputLifecycleTest {

    @Test
    public void recordsDefaultOutputLifecycle() throws IOException {
        System.clearProperty("jjb.jackson.noAutoCloseTarget");
        System.clearProperty("jjb.jackson.noFlushAfterWriteValue");
        CountingOutputStream output = new CountingOutputStream();

        new UsersJsonProvider().jackson().writeValue(output, new Users());

        System.out.printf("Jackson default: flush=%d, close=%d%n", output.flushes, output.closes);
        assertEquals(1, output.closes);
    }

    @Test
    public void recordsOutputLifecycleWithoutAutoCloseTarget() throws IOException {
        System.setProperty("jjb.jackson.noAutoCloseTarget", "true");
        try {
            CountingOutputStream output = new CountingOutputStream();

            new UsersJsonProvider().jackson().writeValue(output, new Users());

            System.out.printf("Jackson AUTO_CLOSE_TARGET disabled: flush=%d, close=%d%n",
                    output.flushes, output.closes);
            assertEquals(0, output.closes);
        } finally {
            System.clearProperty("jjb.jackson.noAutoCloseTarget");
        }
    }

    private static final class CountingOutputStream extends ByteArrayOutputStream {
        private int flushes;
        private int closes;

        @Override
        public void flush() throws IOException {
            flushes++;
            super.flush();
        }

        @Override
        public void close() throws IOException {
            closes++;
            super.close();
        }
    }
}
