package com.moa.backend.group.infrastructure.storage;

import com.moa.backend.common.exception.BusinessException;
import com.moa.backend.common.exception.ErrorCode;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Set;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Profile;
import org.springframework.core.io.Resource;
import org.springframework.core.io.UrlResource;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.multipart.MultipartFile;

@Component
@Profile("local")
public class LocalFriendPostPhotoStorage {
    private static final long MAX_PHOTO_SIZE_BYTES = 10 * 1024 * 1024;
    private static final Set<String> ALLOWED_CONTENT_TYPES = Set.of(MediaType.IMAGE_JPEG_VALUE, MediaType.IMAGE_PNG_VALUE, "image/webp");

    private final Path storageDirectory;

    public LocalFriendPostPhotoStorage(@Value("${moa.photo-storage.directory:${java.io.tmpdir}/moa-post-photos}") String storageDirectory) {
        this.storageDirectory = Path.of(storageDirectory).toAbsolutePath().normalize();
    }

    public StoredPhoto store(MultipartFile photo) {
        validate(photo);
        String fileName = UUID.randomUUID() + extensionFor(photo.getContentType());
        Path target = resolve(fileName);

        try {
            Files.createDirectories(storageDirectory);
            try (InputStream inputStream = photo.getInputStream()) {
                Files.copy(inputStream, target, StandardCopyOption.REPLACE_EXISTING);
            }
            return new StoredPhoto(fileName, contentTypeFor(fileName));
        } catch (IOException exception) {
            throw new BusinessException(ErrorCode.INTERNAL_ERROR);
        }
    }

    public Resource load(String fileName) {
        Path file = resolve(fileName);
        try {
            Resource resource = new UrlResource(file.toUri());
            if (!resource.exists() || !resource.isReadable()) {
                throw new BusinessException(ErrorCode.POST_NOT_FOUND);
            }
            return resource;
        } catch (IOException exception) {
            throw new BusinessException(ErrorCode.POST_NOT_FOUND);
        }
    }

    public MediaType contentType(String fileName) {
        return contentTypeFor(fileName);
    }

    public void delete(String fileName) {
        try {
            Files.deleteIfExists(resolve(fileName));
        } catch (IOException exception) {
            throw new BusinessException(ErrorCode.INTERNAL_ERROR);
        }
    }

    private void validate(MultipartFile photo) {
        if (photo == null || photo.isEmpty() || photo.getSize() > MAX_PHOTO_SIZE_BYTES || !ALLOWED_CONTENT_TYPES.contains(photo.getContentType())) {
            throw new BusinessException(ErrorCode.INVALID_REQUEST);
        }
    }

    private Path resolve(String fileName) {
        Path file = storageDirectory.resolve(fileName).normalize();
        if (!file.getParent().equals(storageDirectory) || !fileName.matches("[0-9a-fA-F-]+\\.(jpg|png|webp)")) {
            throw new BusinessException(ErrorCode.POST_NOT_FOUND);
        }
        return file;
    }

    private String extensionFor(String contentType) {
        return switch (contentType) {
            case MediaType.IMAGE_JPEG_VALUE -> ".jpg";
            case MediaType.IMAGE_PNG_VALUE -> ".png";
            case "image/webp" -> ".webp";
            default -> throw new BusinessException(ErrorCode.INVALID_REQUEST);
        };
    }

    private MediaType contentTypeFor(String fileName) {
        if (fileName.endsWith(".jpg")) {
            return MediaType.IMAGE_JPEG;
        }
        if (fileName.endsWith(".png")) {
            return MediaType.IMAGE_PNG;
        }
        if (fileName.endsWith(".webp")) {
            return MediaType.parseMediaType("image/webp");
        }
        throw new BusinessException(ErrorCode.POST_NOT_FOUND);
    }

    public static class StoredPhoto {
        private final String fileName;
        private final MediaType contentType;

        public StoredPhoto(String fileName, MediaType contentType) {
            this.fileName = fileName;
            this.contentType = contentType;
        }

        public String getFileName() {
            return fileName;
        }

        public MediaType getContentType() {
            return contentType;
        }
    }
}
