package org.example.guiwu.service;

import org.example.guiwu.exception.BusinessException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

@Service
public class FileStorageService {

    private static final Set<String> ALLOWED_EXTENSIONS = Set.of("jpg", "jpeg", "png", "gif", "webp");

    @Value("${file.upload-dir:uploads}")
    private String uploadDir;

    @Value("${file.max-size:5242880}")
    private long maxSize;

    public Map<String, String> store(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new BusinessException("上传文件不能为空");
        }
        if (file.getSize() > maxSize) {
            throw new BusinessException("图片大小不能超过 5MB");
        }

        String originalName = StringUtils.cleanPath(
                file.getOriginalFilename() == null ? "file" : file.getOriginalFilename());
        String extension = StringUtils.getFilenameExtension(originalName);
        if (extension == null) {
            throw new BusinessException("文件格式不支持");
        }
        extension = extension.toLowerCase(Locale.ROOT);
        if (!ALLOWED_EXTENSIONS.contains(extension)) {
            throw new BusinessException("只支持 jpg、jpeg、png、gif、webp 图片");
        }

        LocalDate today = LocalDate.now();
        String year = String.valueOf(today.getYear());
        String month = String.format("%02d", today.getMonthValue());
        Path directory = Paths.get(uploadDir, year, month).toAbsolutePath().normalize();

        try {
            Files.createDirectories(directory);
            String fileName = UUID.randomUUID().toString().replace("-", "") + "." + extension;
            Path target = directory.resolve(fileName);
            file.transferTo(target.toFile());

            String filePath = "/uploads/" + year + "/" + month + "/" + fileName;
            Map<String, String> result = new LinkedHashMap<>();
            result.put("filePath", filePath);
            result.put("fileName", originalName);
            result.put("url", filePath);
            return result;
        } catch (IOException e) {
            throw new BusinessException("文件保存失败：" + e.getMessage());
        }
    }

    /**
     * 把 /uploads/... 地址还原成本地文件路径，非法地址或文件不存在时返回 null。
     */
    public Path resolve(String url) {
        if (!StringUtils.hasText(url) || !url.startsWith("/uploads/")) {
            return null;
        }
        Path base = Paths.get(uploadDir).toAbsolutePath().normalize();
        Path target = base.resolve(url.substring("/uploads/".length())).normalize();
        if (!target.startsWith(base) || !Files.isRegularFile(target)) {
            return null;
        }
        return target;
    }
}
