package com.erp.chat_service.service;

import com.erp.chat_service.entity.FileAttachment;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.PutObjectRequest;
import software.amazon.awssdk.services.s3.model.DeleteObjectRequest;

import java.io.IOException;
import java.util.UUID;

@Slf4j
@Service
public class FileStorageService {

    @Autowired
    private S3Client s3Client;

    @Value("${project.supabase.bucket}")
    private String bucket;

    public FileAttachment uploadFile(MultipartFile file) {
        try {
            // Validate file
            if (file.isEmpty()) {
                throw new IllegalArgumentException("File is empty");
            }

            // Generate unique file name
            String originalFileName = file.getOriginalFilename();
            String fileExtension = getFileExtension(originalFileName);
            String uniqueFileName = UUID.randomUUID() + "_" + System.currentTimeMillis() + fileExtension;
            String filePath = "chat-attachments/" + uniqueFileName;

            // Upload to Supabase
            PutObjectRequest putObjectRequest = PutObjectRequest.builder()
                    .bucket(bucket)
                    .key(filePath)
                    .contentType(file.getContentType())
                    .contentLength(file.getSize())
                    .build();

            s3Client.putObject(putObjectRequest, RequestBody.fromBytes(file.getBytes()));

            // Create file attachment record
            FileAttachment attachment = new FileAttachment();
            attachment.setFileName(originalFileName);
            attachment.setFileUrl(generateFileUrl(filePath));
            attachment.setFileType(file.getContentType());
            attachment.setFileSize(file.getSize());
            attachment.setSupabasePath(filePath);

            log.info("File uploaded successfully: {}", originalFileName);
            return attachment;

        } catch (IOException e) {
            log.error("Error uploading file: {}", file.getOriginalFilename(), e);
            throw new RuntimeException("File upload failed: " + e.getMessage());
        }
    }

    public void deleteFile(String supabasePath) {
        try {
            DeleteObjectRequest deleteObjectRequest = DeleteObjectRequest.builder()
                    .bucket(bucket)
                    .key(supabasePath)
                    .build();

            s3Client.deleteObject(deleteObjectRequest);
            log.info("File deleted successfully: {}", supabasePath);

        } catch (Exception e) {
            log.error("Error deleting file: {}", supabasePath, e);
            throw new RuntimeException("File deletion failed: " + e.getMessage());
        }
    }

    private String getFileExtension(String fileName) {
        if (fileName == null || !fileName.contains(".")) {
            return "";
        }
        return fileName.substring(fileName.lastIndexOf("."));
    }

    private String generateFileUrl(String filePath) {
        // Supabase public URL format
        return String.format("%s/storage/v1/object/public/%s/%s",
                System.getenv("SUPABASE_URL"), bucket, filePath);
    }
}