package com.example.demo.minio.utils;

import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.springframework.util.Assert;

/**
 * Утилита для формирования путей в MinIO
 */
public final class MinioPath {
    private MinioPath() {
    }

    /**
     * Сформировать путь в MinIO из составных частей
     *
     * @param first первая часть пути
     * @param more  остальные части пути
     * @return путь в MinIO
     */
    public static String of(@NotNull final String first, @Nullable final String... more) {
        Assert.notNull(first, "не передана первая часть пути");
        if (more == null || more.length == 0) {
            return first;
        }
        StringBuilder sb = new StringBuilder();
        sb.append(first);
        for (String segment : more) {
            if (!segment.isEmpty()) {
                if (!sb.isEmpty()) {
                    sb.append('/');
                }
                sb.append(segment);
            }
        }
        return sb.toString();
    }

    /**
     * Сформировать путь в MinIO из составных частей в виде массива строк
     *
     * @param segments части пути
     *
     * @return путь в MinIO
     */
    public static String of(@NotNull final String[] segments) {
        StringBuilder sb = new StringBuilder();
        int segmentsAmount = segments.length;
        for (int i = 0; i < segmentsAmount; i++) {
            sb.append(segments[i]);
            if (i < segmentsAmount - 1) {
                sb.append('/');
            }
        }
        return sb.toString();
    }
}
