package com.example.demo.minio;

import lombok.Getter;
import lombok.Setter;
import lombok.ToString;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.event.EventListener;

/**
 * Конфигурация хранилища Minio
 */
@Slf4j
@Getter
@Setter
@ToString
@Configuration
@ConfigurationProperties("minio")
public class MinioStorageProperties {
    /**
     * Адрес Minio
     */
    private String url;
    /**
     * Ключ доступа к Minio
     */
    private String accessKey;
    /**
     * Секрет доступа к Minio
     */
    private String secretKey;
    /**
     * Бакет
     */
    private String bucket;

    @EventListener(ApplicationReadyEvent.class)
    public void selfLog() {
        log.info("{}", toLogString());
    }

    private String toLogString() {
        int accKeyLen = (accessKey != null) ? accessKey.length() : -1;
        int secKeyLen = (secretKey != null) ? secretKey.length() : -1;
        return "MinioProperties values:"
                + "\n\turl = " + url
                + "\n\taccessKey = *** (length: " + accKeyLen + ")"
                + "\n\tsecretKey = *** (length: " + secKeyLen + ")"
                + "\n\tbucket = " + bucket;
    }
}
