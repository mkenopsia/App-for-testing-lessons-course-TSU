package com.example.demo.minio;

import com.example.demo.minio.utils.MinioPath;
import com.example.demo.minio.utils.Plumber;
import io.minio.*;
import io.minio.errors.ErrorResponseException;
import io.minio.messages.Item;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Component;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.NoSuchFileException;
import java.util.ArrayList;
import java.util.List;

/**
 * Клиент хранилища MinIO
 */
@Slf4j
@Component
public final class MinioStorageClient {
    /**
     * Размер буффера для записи файла в MinIO
     */
    public static final long BUFFER_SIZE = 5242880L;
    /**
     * Клиент для работы с хранилищем MinIO
     */
    private final MinioClient minioClient;
    /**
     * Конфигурация хранилища MinIO
     */
    private final MinioStorageProperties minioProperties;

    /**
     * Конструктор
     *
     * @param minioProperties конфигурация сервиса Minio
     */
    @Autowired
    public MinioStorageClient(final MinioStorageProperties minioProperties) {
        this.minioProperties = minioProperties;
        this.minioClient = MinioClient.builder()
                .endpoint(this.minioProperties.getUrl())
                .credentials(this.minioProperties.getAccessKey(), this.minioProperties.getSecretKey())
                .build();
    }

    /**
     * Сохраняет данные в файл
     *
     * @param dirPath  директория
     * @param fileName имя файла
     * @param data     содержимое файла (данные)
     * @return полный путь к файлу
     */
    public String save(final String dirPath, final String fileName, final String data) {
        return save(dirPath, fileName, data.getBytes(StandardCharsets.UTF_8));
    }

    /**
     * Сохраняет данные в файл
     *
     * @param dirPath  директория
     * @param fileName имя файла
     * @param data     содержимое файла (данные)
     * @return полный путь к файлу
     */
    public String save(final String dirPath, final String fileName, final byte[] data) {
        return save(dirPath, fileName, new ByteArrayInputStream(data));
    }

    /**
     * Сохраняет данные в файл
     *
     * @param dirPath     директория
     * @param fileName    имя файла
     * @param inputStream поток байт (данные)
     * @return полный путь к файлу
     */
    public String save(final String dirPath, final String fileName, final InputStream inputStream) {
        String path = MinioPath.of(dirPath, fileName);
        return save(path, inputStream);
    }

    /**
     * Сохраняет данные в файл
     *
     * @param path        путь к файлу
     * @param inputStream поток байт (данные)
     * @return путь к файлу
     */
    public String save(final String path, final InputStream inputStream) {
        String url = minioProperties.getUrl();
        String bucket = minioProperties.getBucket();
        log.debug("Сохранение файла: {} [bucket: {}, url: {}]", path, bucket, url);
        PutObjectArgs args = PutObjectArgs.builder()
                .bucket(minioProperties.getBucket())
                .object(path)
                .stream(inputStream, -1, BUFFER_SIZE)
                .build();
        try {
            minioClient.putObject(args);
            log.debug("Сохранён файл: {}", path);
            return path;
        } catch (Exception ex) {
            throw new MinioStorageException("Ошибка сохранения файла", path, ex);
        }
    }

    /**
     * Читает данные файла
     *
     * @param path полный путь к файлу
     * @return поток байт (данные) файла
     */
    public InputStream read(final String path) {
        String url = minioProperties.getUrl();
        String bucket = minioProperties.getBucket();
        log.debug("Чтение файла: {} [bucket: {}, url: {}]", path, bucket, url);
        GetObjectArgs args = GetObjectArgs.builder()
                .bucket(bucket)
                .object(path)
                .build();
        try {
            return minioClient.getObject(args);
        } catch (Exception ex) {
            throw new MinioStorageException("Ошибка чтения файла", path, ex);
        }
    }

    /**
     * Удаляет объект
     *
     * @param path путь к объекту
     */
    public void delete(final String path) {
        String url = minioProperties.getUrl();
        String bucket = minioProperties.getBucket();
        log.debug("Удаление объекта: {} [bucket: {}, url: {}]", path, bucket, url);
        RemoveObjectArgs args = RemoveObjectArgs.builder()
                .bucket(minioProperties.getBucket())
                .object(path)
                .build();
        try {
            minioClient.removeObject(args);
            log.debug("Удалён объект: {}", path);
        } catch (Exception ex) {
            throw new MinioStorageException("Ошибка удаления объекта", path, ex);
        }
    }

    public void deleteDirectory(final String path) {
        try {
            Iterable<Result<Item>> results = this.minioClient.listObjects(
                    ListObjectsArgs.builder()
                            .bucket(minioProperties.getBucket())
                            .prefix(path)
                            .recursive(true)
                            .build()
            );

            for (Result<Item> res : results) {
                this.minioClient.removeObject(
                        RemoveObjectArgs.builder()
                                .bucket(minioProperties.getBucket())
                                .object(res.get().objectName())
                                .build()
                );
            }
        } catch (Exception exception) {
            throw new RuntimeException();
        }
    }

    /**
     * Получает размер файла
     *
     * @param path путь к файлу
     * @return размер файла
     */
    public long getSize(final String path) {
        String url = minioProperties.getUrl();
        String bucket = minioProperties.getBucket();
        log.debug("Получение размера файла: {} [bucket: {}, url: {}]", path, bucket, url);
        StatObjectArgs args = StatObjectArgs.builder()
                .bucket(minioProperties.getBucket())
                .object(path)
                .build();
        try {
            return minioClient.statObject(args)
                    .size();
        } catch (Exception ex) {
            throw new MinioStorageException("Ошибка получения размера файла", path, ex);
        }
    }

    /**
     * Открывает {@link OutputStream} для записи файла
     *
     * @param path путь к файлу
     * @return {@link OutputStream}
     */
    public OutputStream openOutputStream(final String path) throws IOException {
        return Plumber.createPipe(inputStream -> save(path, inputStream));
    }

    /**
     * Проверяет существование объекта по указанному пути
     *
     * @param path путь к объекту
     * @return {@code true} - объект существует,<br/> {@code false} - объект не найден
     */
    public boolean exists(final String path) {
        String url = minioProperties.getUrl();
        String bucket = minioProperties.getBucket();
        log.debug("Проверка существования объекта: {} [bucket: {}, url: {}]", path, bucket, url);
        StatObjectArgs args = StatObjectArgs.builder()
                .bucket(minioProperties.getBucket())
                .object(path)
                .build();
        try {
            minioClient.statObject(args);
            log.debug("Объект существует {}", path);
            return true;
        } catch (ErrorResponseException e) {
            log.debug("Объект отсутствует {}", path);
            return false;
        } catch (Exception ex) {
            throw new MinioStorageException("Ошибка проверки существования объекта", path, ex);
        }
    }

    /**
     * Копирует файл
     *
     * @param from откуда - путь к файлу
     * @param to   куда - путь к файлу
     * @return {@code to} - путь к копии
     */
    public String copy(final String from, final String to) {
        String url = minioProperties.getUrl();
        String bucket = minioProperties.getBucket();
        log.debug("Копирование файла из {} в {} [bucket: {}, url: {}]", from, to, bucket, url);
        CopySource copySource = CopySource.builder()
                .bucket(minioProperties.getBucket())
                .object(from)
                .build();
        CopyObjectArgs args = CopyObjectArgs.builder()
                .bucket(minioProperties.getBucket())
                .source(copySource)
                .object(to)
                .build();
        try {
            minioClient.copyObject(args);
            log.debug("Скопирован файл из {} в {}", from, to);
            return to;
        } catch (Exception ex) {
            throw new MinioStorageException("Ошибка копирования файла", to, ex);
        }
    }


    /**
     * Получает MinIO ресурс (см. {@link Resource} )
     *
     * @param path путь до файла
     * @return {@link Resource}
     */
    public Resource getResource(final String path) {
        String url = minioProperties.getUrl() + "/" + minioProperties.getBucket() + "/" + path;
        return MinioResource.builder()
                .client(this)
                .url(url)
                .path(path)
                .build();
    }

    /**
     * Получает список файлов в директории
     *
     * @param path путь к файлам
     * @return список файлов
     */
    public List<String> getFileList(final String path) {
        try {
            String url = minioProperties.getUrl();
            String bucket = minioProperties.getBucket();
            log.debug("Получение списка в файлов в minio: {} [bucket: {}, url: {}]", path, bucket, url);
            List<String> fileNameList = new ArrayList<>();
            ListObjectsArgs listObjectsArgs = ListObjectsArgs.builder()
                    .bucket(bucket)
                    .prefix(path)
                    .build();
            Iterable<Result<Item>> results = minioClient.listObjects(listObjectsArgs);
            for (Result<Item> result : results) {
                Item item = result.get();
                if (item.objectName().startsWith(path)) {
                    fileNameList.add(item.objectName());
                }
            }
            return fileNameList;
        } catch (Exception ex) {
            throw new MinioStorageException("Ошибка чтения списка файлов", path, ex);
        }
    }

    /**
     * Получает список файлов в директории рекурсивно
     *
     * @param path путь к файлам
     * @return список файлов
     */
    public List<String> getFileListRecursively(final String path) {
        try {
            String url = minioProperties.getUrl();
            String bucket = minioProperties.getBucket();
            log.debug("Рекурсивное получение списка в файлов в minio: {} [bucket: {}, url: {}]", path, bucket, url);
            List<String> fileNameList = new ArrayList<>();
            ListObjectsArgs listObjectsArgs = ListObjectsArgs.builder()
                    .bucket(bucket)
                    .prefix(path)
                    .recursive(true)
                    .build();
            Iterable<Result<Item>> results = minioClient.listObjects(listObjectsArgs);
            for (Result<Item> result : results) {
                Item item = result.get();
                if (item.objectName().startsWith(path)) {
                    fileNameList.add(item.objectName());
                }
            }
            return fileNameList;
        } catch (Exception ex) {
            throw new MinioStorageException("Ошибка чтения списка файлов", path, ex);
        }
    }
}
