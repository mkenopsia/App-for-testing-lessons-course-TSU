package com.example.demo;

import com.example.demo.minio.MinioStorageClient;
import com.example.demo.minio.MinioStorageProperties;
import com.example.demo.minio.utils.MinioPath;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

@Service
@RequiredArgsConstructor
@Slf4j
public class FileStorageService {

    private final MinioStorageClient minioStorageClient;
    private final MinioStorageProperties minioProperties;

    public List<String> uploadFiles(List<MultipartFile> photos, String root, String directory) throws IOException {
        List<String> urls = new ArrayList<>();
        String dirPath = MinioPath.of(root, directory);
        for (var photo : photos) {
            String url = minioStorageClient.save(dirPath, photo.getOriginalFilename(), photo.getBytes());
            url = minioProperties.getUrl() + "/" + minioProperties.getBucket() + "/" + url;
            log.info("Сохранено фото по ссылке {}", url);
            urls.add(url);
        }

        return urls;
    }

    public void deleteAllFiles(String root, String directory) {
        String dirPath = MinioPath.of(root, directory);
        minioStorageClient.deleteDirectory(dirPath);
        log.info("Удалены фото из директории {}", dirPath);
    }

    public void deleteFile(String root, String directory, String filename) {
        String path = MinioPath.of(root, directory, filename);
        minioStorageClient.delete(path);
        log.info("Удалено фото {}", path);
    }
}
