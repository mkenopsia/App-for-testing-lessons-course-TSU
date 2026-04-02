package com.example.demo.minio;

import lombok.Builder;
import org.jetbrains.annotations.NotNull;
import org.springframework.core.io.AbstractResource;
import org.springframework.core.io.Resource;
import org.springframework.util.StringUtils;

import java.io.IOException;
import java.io.InputStream;

/**
 * MinIO ресурс (см. {@link Resource})
 */
public final class MinioResource extends AbstractResource {
    /**
     * URL ресурса
     */
    private final String url;
    /**
     * Путь до ресурса
     */
    private final String path;
    /**
     * Клиент для получения ресурса
     */
    private final MinioStorageClient client;

    @Builder
    public MinioResource(final MinioStorageClient client, final String url, final String path) {
        this.client = client;
        this.url = url;
        this.path = path;
    }

    @NotNull
    @Override
    public String getDescription() {
        return "MinIO resource from url: " + url;
    }

    @NotNull
    @Override
    public InputStream getInputStream() throws IOException {
        return client.read(path);
    }

    @Override
    public String getFilename() {
        return StringUtils.getFilename(path);
    }

    @Override
    public long contentLength() throws IOException {
        return client.getSize(path);
    }
}
