package com.example.demo.minio;

/**
 * Ошибка работы с хранилищем MinIO
 */
public class MinioStorageException extends RuntimeException {
    public MinioStorageException(final String message, final String path, final Exception ex) {
        super(message + ": " + path, ex);
    }
}
