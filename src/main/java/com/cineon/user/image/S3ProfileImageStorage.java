package com.cineon.user.image;

import com.cineon.user.exception.ProfileImageException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;
import software.amazon.awssdk.core.exception.SdkException;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.DeleteObjectRequest;
import software.amazon.awssdk.services.s3.model.GetObjectRequest;
import software.amazon.awssdk.services.s3.model.PutObjectRequest;
import software.amazon.awssdk.services.s3.presigner.S3Presigner;
import software.amazon.awssdk.services.s3.presigner.model.GetObjectPresignRequest;

import java.io.IOException;
import java.time.Duration;
import java.util.Set;
import java.util.UUID;

@Component
@Profile("prod")
public class S3ProfileImageStorage implements ProfileImageStorage {

    private static final String PROFILE_IMAGE_PREFIX = "profile-images/";
    private static final Set<String> ALLOWED_EXTENSIONS =
            Set.of("jpg", "jpeg", "png", "gif", "webp");

    private final S3Client s3Client;
    private final S3Presigner s3Presigner;
    private final String bucket;

    public S3ProfileImageStorage(
            S3Client s3Client,
            S3Presigner s3Presigner,
            @Value("${app.storage.bucket}") String bucket
    ) {
        this.s3Client = s3Client;
        this.s3Presigner = s3Presigner;
        this.bucket = bucket;
    }

    @Override
    public String upload(MultipartFile file) {
        String extension = StringUtils.getFilenameExtension(
                file.getOriginalFilename()
        );

        if (!StringUtils.hasText(extension)) {
            throw new ProfileImageException();
        }

        extension = extension.toLowerCase();

        if (!ALLOWED_EXTENSIONS.contains(extension)) {
            throw new ProfileImageException();
        }

        String imageKey =
                PROFILE_IMAGE_PREFIX + UUID.randomUUID() + "." + extension;

        PutObjectRequest request = PutObjectRequest.builder()
                .bucket(bucket)
                .key(imageKey)
                .contentType(file.getContentType())
                .build();

        try {
            s3Client.putObject(
                    request,
                    RequestBody.fromInputStream(
                            file.getInputStream(),
                            file.getSize()
                    )
            );

            return imageKey;
        } catch (IOException | SdkException e) {
            throw new ProfileImageException();
        }
    }

    @Override
    public void delete(String imageKey) {
        if (!StringUtils.hasText(imageKey)) {
            return;
        }

        DeleteObjectRequest request = DeleteObjectRequest.builder()
                .bucket(bucket)
                .key(imageKey)
                .build();

        try {
            s3Client.deleteObject(request);
        } catch (SdkException e) {
            throw new ProfileImageException();
        }
    }

    @Override
    public String getUrl(String imageKey) {
        if (!StringUtils.hasText(imageKey)) {
            return null;
        }

        GetObjectRequest getObjectRequest = GetObjectRequest.builder()
                .bucket(bucket)
                .key(imageKey)
                .build();

        GetObjectPresignRequest presignRequest =
                GetObjectPresignRequest.builder()
                        .signatureDuration(Duration.ofMinutes(10))
                        .getObjectRequest(getObjectRequest)
                        .build();

        try {
            return s3Presigner.presignGetObject(presignRequest)
                    .url()
                    .toString();
        } catch (SdkException e) {
            throw new ProfileImageException();
        }
    }
}