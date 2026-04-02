package com.example.demo.minio;

import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;

/**
 * Авто-конфигурация для хранилища minio
 */
@Configuration
@Import({MinioStorageProperties.class, MinioStorageClient.class})
public class MinioStorageAutoConfiguration {
}
