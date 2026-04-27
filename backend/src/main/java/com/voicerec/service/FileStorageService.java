package com.voicerec.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import javax.annotation.PostConstruct;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.UUID;

@Service
public class FileStorageService {
    
    private static final Logger logger = LoggerFactory.getLogger(FileStorageService.class);
    
    @Value("${file.upload-dir:uploads}")
    private String uploadDir;
    
    private Path rootLocation;
    
    @PostConstruct
    public void init() {
        this.rootLocation = Paths.get(uploadDir).toAbsolutePath().normalize();
        try {
            Files.createDirectories(this.rootLocation);
            logger.info("文件存储目录初始化: {}", rootLocation);
        } catch (Exception ex) {
            throw new RuntimeException("无法创建文件上传目录", ex);
        }
    }
    
    public String store(MultipartFile file) {
        try {
            if (file.isEmpty()) {
                throw new RuntimeException("上传文件为空");
            }
            
            String originalFilename = file.getOriginalFilename();
            String extension = "";
            if (originalFilename != null && originalFilename.contains(".")) {
                extension = originalFilename.substring(originalFilename.lastIndexOf("."));
            }
            
            String datePath = LocalDate.now().format(DateTimeFormatter.ofPattern("yyyy/MM/dd"));
            Path dateDir = rootLocation.resolve(datePath);
            Files.createDirectories(dateDir);
            
            String filename = UUID.randomUUID() + extension;
            Path targetLocation = dateDir.resolve(filename);
            
            Files.copy(file.getInputStream(), targetLocation, StandardCopyOption.REPLACE_EXISTING);
            
            String storedPath = datePath + "/" + filename;
            logger.info("文件存储成功: {}", storedPath);
            return storedPath;
        } catch (IOException ex) {
            logger.error("文件存储失败", ex);
            throw new RuntimeException("文件存储失败: " + ex.getMessage(), ex);
        }
    }
    
    public Path load(String filename) {
        return rootLocation.resolve(filename);
    }
    
    public byte[] loadAsBytes(String filename) {
        try {
            Path file = load(filename);
            return Files.readAllBytes(file);
        } catch (IOException ex) {
            logger.error("读取文件失败: {}", filename, ex);
            throw new RuntimeException("读取文件失败: " + ex.getMessage(), ex);
        }
    }
    
    public String getFileExtension(String filename) {
        if (filename == null) {
            return "mp3";
        }
        int dotIndex = filename.lastIndexOf(".");
        if (dotIndex == -1 || dotIndex == filename.length() - 1) {
            return "mp3";
        }
        return filename.substring(dotIndex + 1).toLowerCase();
    }
}
