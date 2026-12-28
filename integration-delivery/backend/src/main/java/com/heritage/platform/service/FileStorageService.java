package com.heritage.platform.service;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Set;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.FileSystemResource;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

@Service
public class FileStorageService {

  private static final Logger log = LoggerFactory.getLogger(FileStorageService.class);
  private final Path uploadDir;
  private final Set<String> allowedExtensions;

  public FileStorageService(
      @Value("${file.upload-dir:./uploads}") String uploadPath,
      @Value("${file.allowed-extensions:jpg,jpeg,png,gif,webp}") String extensions) {
    this.uploadDir = Paths.get(uploadPath).toAbsolutePath().normalize();
    this.allowedExtensions = Set.of(extensions.toLowerCase().split(","));
    try {
      Files.createDirectories(this.uploadDir);
    } catch (IOException e) {
      throw new RuntimeException("Could not create upload directory", e);
    }
  }

  /**
   * 存储上传文件，返回可访问的 URL 路径。
   */
  public String store(MultipartFile file) {
    String originalName = file.getOriginalFilename();
    if (originalName == null || originalName.isBlank()) {
      throw new IllegalArgumentException("File name must not be empty");
    }

    String ext = getExtension(originalName).toLowerCase();
    if (!allowedExtensions.contains(ext)) {
      throw new IllegalArgumentException(
          "File type not allowed: " + ext + ". Allowed: " + allowedExtensions);
    }

    // 按日期分目录
    String dateDir = LocalDate.now().format(DateTimeFormatter.ofPattern("yyyy/MM/dd"));
    Path targetDir = uploadDir.resolve(dateDir);
    try {
      Files.createDirectories(targetDir);
    } catch (IOException e) {
      throw new RuntimeException("Could not create date directory", e);
    }

    String storedName = UUID.randomUUID() + "." + ext;
    Path targetPath = targetDir.resolve(storedName);

    try (InputStream in = file.getInputStream()) {
      Files.copy(in, targetPath, StandardCopyOption.REPLACE_EXISTING);
    } catch (IOException e) {
      throw new RuntimeException("Failed to store file", e);
    }

    String relativePath = dateDir + "/" + storedName;
    log.info("File stored: {}", relativePath);
    return "/uploads/" + relativePath;
  }

  private String getExtension(String filename) {
    int dot = filename.lastIndexOf('.');
    return dot < 0 ? "" : filename.substring(dot + 1);
  }

  public FileSystemResource getRecognitionImage(String imageUrl) {
    String prefix = "/uploads/";
    if (!imageUrl.startsWith(prefix)) {
      throw new IllegalArgumentException("请先上传用于识读的图片。");
    }
    Path image = uploadDir.resolve(imageUrl.substring(prefix.length())).normalize();
    if (!image.startsWith(uploadDir) || !Files.isRegularFile(image)) {
      throw new IllegalArgumentException("未找到已上传的识读图片。");
    }
    try {
      Path realImage = image.toRealPath();
      if (!realImage.startsWith(uploadDir.toRealPath())) {
        throw new IllegalArgumentException("识读图片路径无效。");
      }
      if (!Set.of("jpg", "jpeg", "png", "webp").contains(getExtension(image.toString()).toLowerCase(java.util.Locale.ROOT))) {
        throw new IllegalArgumentException("识读图片须为 JPG、PNG 或 WebP 格式。");
      }
      if (Files.size(realImage) > 8 * 1024 * 1024) {
        throw new IllegalArgumentException("识读图片不能超过 8 MB。");
      }
      return new FileSystemResource(realImage);
    } catch (IOException error) {
      throw new IllegalArgumentException("无法读取已上传的识读图片。", error);
    }
  }
}
