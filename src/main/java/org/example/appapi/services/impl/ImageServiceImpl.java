package org.example.appapi.services.impl;

import org.example.appapi.services.ImageService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.DeleteObjectRequest;
import software.amazon.awssdk.services.s3.model.PutObjectRequest;

import java.util.Map;
import java.util.UUID;

@Service
public class ImageServiceImpl implements ImageService {


    private final S3Client s3Client;

    @Value("${R2_BUCKET}")
    private String bucket;

    private static final Map<String, String> ALLOWED_EXTENSIONS = Map.of(
            "image/jpeg", ".jpg",
            "image/png", ".png",
            "image/webp", ".webp",
            "image/gif", ".gif"
    );

    public ImageServiceImpl(S3Client s3Client) {
        this.s3Client = s3Client;
    }

    @Override
    public String uploadImage(MultipartFile file) {
        String contentType = file.getContentType();
        String extension = ALLOWED_EXTENSIONS.get(contentType);
        String key = "images/" + UUID.randomUUID() + "." + extension;

        if (file.isEmpty()) {
            throw new IllegalArgumentException("File is empty");
        }
        // Unknow format file
        if (extension == null) {
            throw new IllegalArgumentException("Unsupported image format");
        }
        // Maximum upload size: 5 MB
        if (file.getSize() > 5 * 1024 * 1024) {
            throw new IllegalArgumentException("File require only under 5 MB");
        }

        try {
            PutObjectRequest putObjectRequest = PutObjectRequest.builder().
                    bucket(bucket)
                    .key(key)
                    .contentType(contentType)
                    .build();
            s3Client.putObject(
                    putObjectRequest,
                    RequestBody.fromBytes(file.getBytes())
                    );
            return key;
        }catch (Exception e) {
            throw new IllegalStateException("Failed to read image file", e);
        }
    }

    @Override
    public void deleteImage(String key) {

        if (key == null) {
            throw new IllegalArgumentException("invalid key image");
        }

        DeleteObjectRequest request = DeleteObjectRequest.builder()
                .bucket(bucket)
                .key(key)
                .build();

        s3Client.deleteObject(request);
    }
}
