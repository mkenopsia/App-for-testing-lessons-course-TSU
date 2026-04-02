package com.example.demo.minio.utils;

import java.io.*;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Future;
import java.util.function.Consumer;

/**
 * Водопроводчик - утилита для работы с трубами, по которым текут байты.<br/>
 */
public final class Plumber {
    /**
     * Размер буфера между входной и сливной трубой (диаметр соединительной трубки)
     */
    private static final int PIPE_SIZE = 8192;

    private Plumber() {
    }

    /**
     * Создаёт входную и сливную трубы и соединяет их между собой.<br/>
     * Байты залитые в сливную трубу вытекают из входной.
     *
     * @param inputStreamConsumer потребитель входной трубы
     * @return сливная труба
     * @throws IOException ошибка прокладки трубы
     */
    public static OutputStream createPipe(final Consumer<InputStream> inputStreamConsumer) throws IOException {
        PipedOutputStream pos = new PipedOutputStream();
        PipedInputStream pis = new PipedInputStream(pos, PIPE_SIZE);
        BufferedInputStream bufferedInputStream = new BufferedInputStream(pis);
        BufferedOutputStream bufferedOutputStream = new BufferedOutputStream(pos);
        // Attempting to use both objects from a single thread is not recommended as it may deadlock the thread.
        Future<?> future = CompletableFuture.runAsync(() -> inputStreamConsumer.accept(bufferedInputStream));
        return new BlockingOutputStream(bufferedOutputStream, future);
    }

    /**
     * Блокирующая обёртка сливной трубы.<br/>
     * Блокирует текущий {@link Thread} на этапе закрытия трубы.
     */
    private static class BlockingOutputStream extends OutputStream {
        /**
         * Сливная труба
         */
        private final OutputStream wrapped;
        /**
         * Связь с параллельным {@link Thread}
         */
        private final Future<?> future;

        BlockingOutputStream(final OutputStream outputStream, final Future<?> future) {
            wrapped = outputStream;
            this.future = future;
        }

        @Override
        public void write(final int b) throws IOException {
            wrapped.write(b);
        }

        @Override
        public void write(final byte[] b) throws IOException {
            wrapped.write(b);
        }

        @Override
        public void write(final byte[] b, final int off, final int len) throws IOException {
            wrapped.write(b, off, len);
        }

        @Override
        public void flush() throws IOException {
            wrapped.flush();
        }

        @Override
        public void close() throws IOException {
            wrapped.close();
            // blocking wait
            try {
                future.get();
            } catch (Exception e) {
                throw new IOException(e);
            }
        }
    }
}
