package com.cineon.user.image;

import com.cineon.user.exception.ProfileImageException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.UUID;

@Component
@Profile("local")
public class LocalProfileImageStorage implements ProfileImageStorage {

    private final Path uploadDirectory;

    public LocalProfileImageStorage(
            @Value("${app.storage.local-directory}") String uploadDirectory
    ) {
        this.uploadDirectory = Path.of(uploadDirectory);
    }

    @Override
    public String upload(MultipartFile file) {
        try {
            Files.createDirectories(uploadDirectory);

            String extension = StringUtils.getFilenameExtension(
                    file.getOriginalFilename()
            );

            if (!StringUtils.hasText(extension)) {
                throw new ProfileImageException();
            }

            String filename = UUID.randomUUID() + "." + extension;
            Path targetPath = uploadDirectory.resolve(filename);

            file.transferTo(targetPath);

            return filename;
        } catch (IOException e) {
            throw new ProfileImageException();
        }
    }

    @Override
    public void delete(String imageKey) {
        if (!StringUtils.hasText(imageKey)) {
            return;
        }

        try {
            String filename = Path.of(imageKey).getFileName().toString();
            Files.deleteIfExists(uploadDirectory.resolve(filename));
        } catch (IOException e) {
            throw new ProfileImageException();
        }
    }

    @Override
    public String getUrl(String imageKey) {
        if (!StringUtils.hasText(imageKey)) {
            return null;
        }

        String filename = Path.of(imageKey).getFileName().toString();
        return "/images/" + filename;
    }
}