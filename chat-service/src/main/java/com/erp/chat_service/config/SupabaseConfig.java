package com.erp.chat_service.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import software.amazon.awssdk.auth.credentials.AwsBasicCredentials;
import software.amazon.awssdk.auth.credentials.StaticCredentialsProvider;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.presigner.S3Presigner;

import java.net.URI;

@Configuration
public class SupabaseConfig {

    @Value("${project.supabase.url}")
    private String supabaseUrl;

    @Value("${project.supabase.service-role-key}")
    private String serviceRoleKey;

    @Value("${project.supabase.bucket}")
    private String bucket;

    @Bean
    public S3Client s3Client() {
        // Supabase uses S3-compatible storage
        return S3Client.builder()
                .endpointOverride(URI.create(supabaseUrl + "/storage/v1/s3/" + bucket))
                .credentialsProvider(StaticCredentialsProvider.create(
                        AwsBasicCredentials.create("supabase", serviceRoleKey)
                ))
                .region(Region.of("auto")) // Supabase requires 'auto' region
                .forcePathStyle(true) // Important for S3-compatible services
                .build();
    }

    @Bean
    public S3Presigner s3Presigner() {
        return S3Presigner.builder()
                .endpointOverride(URI.create(supabaseUrl + "/storage/v1/s3/" + bucket))
                .credentialsProvider(StaticCredentialsProvider.create(
                        AwsBasicCredentials.create("supabase", serviceRoleKey)
                ))
                .region(Region.of("auto"))
                .build();
    }
}