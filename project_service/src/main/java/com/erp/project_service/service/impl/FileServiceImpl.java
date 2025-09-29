package com.erp.project_service.service.impl;

import com.erp.project_service.entity.FileMeta;
import com.erp.project_service.entity.Project;
import com.erp.project_service.entity.Task;
import com.erp.project_service.exception.NotFoundException;
import com.erp.project_service.mapper.FileMetaMapper;
import com.erp.project_service.repository.FileMetaRepository;
import com.erp.project_service.repository.ProjectRepository;
import com.erp.project_service.repository.TaskRepository;
import com.erp.project_service.service.interfaces.FileService;
import com.erp.project_service.service.interfaces.ProjectActivityService;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.http.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StreamUtils;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.multipart.MultipartFile;

import java.io.InputStream;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Base64;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class FileServiceImpl implements FileService {

    private final FileMetaRepository repo;
    private final ProjectRepository projectRepository;
    private final TaskRepository taskRepository;
    private final ProjectActivityService activityService;

    private final RestTemplate rest = new RestTemplate();

    @Value("${project.supabase.url}")
    private String supabaseUrl;

    @Value("${project.supabase.service-role-key}")
    private String supabaseServiceKey;

    @Value("${project.supabase.bucket}")
    private String defaultBucket;

    // PUBLIC URL base: https://<ref>.supabase.co/storage/v1/object/public/<bucket>/<path>
    @Value("${project.supabase.public-bucket-base:/storage/v1/object/public}")
    private String publicBase;

    private HttpHeaders supabaseHeaders() {
        HttpHeaders h = new HttpHeaders();
        h.set("apikey", supabaseServiceKey);
        h.set("Authorization", "Bearer " + supabaseServiceKey);
        return h;
    }

    // ---------- Upload Project File ----------
    // ---------- Upload Project File ----------
    @Override
    @Transactional
    public com.erp.project_service.dto.file.FileMetaDto uploadProjectFile(Long projectId, MultipartFile file, String uploadedBy) {
        Project project = projectRepository.findById(projectId).orElseThrow(() -> new NotFoundException("Project not found"));
        // RBAC: uploader must be admin OR assigned to project
        boolean isAdmin = com.erp.project_service.security.SecurityUtils.isAdmin();
        if (!isAdmin && (project.getAssignedEmployeeIds() == null || !project.getAssignedEmployeeIds().contains(uploadedBy))) {
            throw new RuntimeException("Forbidden: not assigned to project");
        }

        String bucket = defaultBucket;
        String safeFilename = sanitizeFilename(file.getOriginalFilename());

        // Create path WITHOUT URL encoding for upload
        String path = String.format("projects/%d/%d-%s-%s",
                projectId, Instant.now().toEpochMilli(), UUID.randomUUID().toString().substring(0,8), safeFilename);

        // ✅ FIX: Use raw path for upload URL (no URL encoding)
        String uploadUrl = supabaseUrl + "/storage/v1/object/" + bucket + "/" + path;

        HttpHeaders headers = supabaseHeaders();
        headers.setContentType(MediaType.parseMediaType(file.getContentType() == null ? "application/octet-stream" : file.getContentType()));

        byte[] body;
        try (InputStream is = file.getInputStream()) {
            body = StreamUtils.copyToByteArray(is);
        } catch (Exception e) {
            throw new RuntimeException("Failed to read file bytes", e);
        }

        HttpEntity<byte[]> req = new HttpEntity<>(body, headers);

        // Try POST first, then PUT
        ResponseEntity<String> resp = rest.exchange(uploadUrl, HttpMethod.POST, req, String.class);
        if (!resp.getStatusCode().is2xxSuccessful()) {
            resp = rest.exchange(uploadUrl, HttpMethod.PUT, req, String.class);
            if (!resp.getStatusCode().is2xxSuccessful()) {
                throw new RuntimeException("Supabase upload failed: " + resp.getStatusCode() + " body=" + resp.getBody());
            }
        }

        // ✅ FIX: Use URL encoding ONLY for public URL (not for upload)
        String publicUrl = supabaseUrl + publicBase + "/" + bucket + "/" + urlEncode(path);

        FileMeta fm = FileMeta.builder()
                .projectId(projectId)
                .filename(safeFilename)
                .bucket(bucket)
                .path(path) // Store raw path
                .url(publicUrl)
                .mimeType(file.getContentType())
                .size(file.getSize())
                .uploadedBy(uploadedBy)
                .build();

        FileMeta saved = repo.save(fm);
        activityService.record(projectId, uploadedBy, "PROJECT_FILE_UPLOADED", saved.getFilename());
        return FileMetaMapper.toDto(saved);
    }

    // ---------- Upload Task File ----------
    @Override
    @Transactional
    public com.erp.project_service.dto.file.FileMetaDto uploadTaskFile(Long taskId, MultipartFile file, String uploadedBy) {
        Task task = taskRepository.findById(taskId).orElseThrow(() -> new NotFoundException("Task not found"));
        // project check
        Project project = projectRepository.findById(task.getProjectId()).orElseThrow(() -> new NotFoundException("Project not found"));

        boolean isAdmin = com.erp.project_service.security.SecurityUtils.isAdmin();
        if (!isAdmin && (project.getAssignedEmployeeIds() == null || !project.getAssignedEmployeeIds().contains(uploadedBy))) {
            throw new RuntimeException("Forbidden: not assigned to project");
        }

        String safeFilename = sanitizeFilename(file.getOriginalFilename());
        String path = String.format("projects/%d/tasks/%d/%d-%s-%s",
                project.getId(), taskId, Instant.now().toEpochMilli(), UUID.randomUUID().toString().substring(0,8), safeFilename);

        String bucket = defaultBucket;
        String uploadUrl = supabaseUrl + "/storage/v1/object/" + bucket + "/" + urlEncode(path);
        HttpHeaders headers = supabaseHeaders();
        headers.setContentType(MediaType.parseMediaType(file.getContentType() == null ? "application/octet-stream" : file.getContentType()));
        byte[] body;
        try (InputStream is = file.getInputStream()) {
            body = StreamUtils.copyToByteArray(is);
        } catch (Exception e) {
            throw new RuntimeException("Failed to read file bytes", e);
        }

        HttpEntity<byte[]> req = new HttpEntity<>(body, headers);
        ResponseEntity<String> resp = rest.exchange(uploadUrl, HttpMethod.POST, req, String.class);
        if (!resp.getStatusCode().is2xxSuccessful()) {
            resp = rest.exchange(uploadUrl, HttpMethod.PUT, req, String.class);
            if (!resp.getStatusCode().is2xxSuccessful()) {
                throw new RuntimeException("Supabase upload failed: " + resp.getStatusCode());
            }
        }

        String publicUrl = supabaseUrl + publicBase + "/" + bucket + "/" + urlEncode(path);

        FileMeta fm = FileMeta.builder()
                .taskId(taskId)
                .projectId(project.getId())
                .filename(safeFilename)
                .bucket(bucket)
                .path(path)
                .url(publicUrl)
                .mimeType(file.getContentType())
                .size(file.getSize())
                .uploadedBy(uploadedBy)
                .build();

        FileMeta saved = repo.save(fm);
        activityService.record(project.getId(), uploadedBy, "TASK_FILE_UPLOADED", saved.getFilename());
        return FileMetaMapper.toDto(saved);
    }

    // ---------- List ----------
    @Override
    public List<com.erp.project_service.dto.file.FileMetaDto> listProjectFiles(Long projectId) {
        return repo.findByProjectId(projectId).stream().map(FileMetaMapper::toDto).collect(Collectors.toList());
    }

    @Override
    public List<com.erp.project_service.dto.file.FileMetaDto> listTaskFiles(Long taskId) {
        return repo.findByTaskId(taskId).stream().map(FileMetaMapper::toDto).collect(Collectors.toList());
    }

    // ---------- Delete ----------
    // ---------- Delete ----------
    @Override
    @Transactional
    public void deleteFile(Long fileId, String actor) {
        FileMeta f = repo.findById(fileId).orElseThrow(() -> new NotFoundException("File not found"));
        // RBAC: admin or uploader or project assigned
        boolean isAdmin = com.erp.project_service.security.SecurityUtils.isAdmin();
        if (!isAdmin && !actor.equals(f.getUploadedBy())) {
            Project p = null;
            if (f.getProjectId() != null) p = projectRepository.findById(f.getProjectId()).orElse(null);
            if (p == null || p.getAssignedEmployeeIds() == null || !p.getAssignedEmployeeIds().contains(actor)) {
                throw new RuntimeException("Forbidden to delete");
            }
        }

        // Delete record
        repo.deleteById(fileId);
        activityService.record(f.getProjectId(), actor, "FILE_DELETED", f.getFilename());

        // ✅ FIX: Use raw path for delete URL
        String deleteUrl = supabaseUrl + "/storage/v1/object/" + f.getBucket() + "/" + f.getPath();
        HttpEntity<Void> req = new HttpEntity<>(supabaseHeaders());
        try {
            ResponseEntity<String> resp = rest.exchange(deleteUrl, HttpMethod.DELETE, req, String.class);
            // ignore failure to delete (but log in real app)
        } catch (Exception ex) {
            // swallow, log
        }
    }

    // ---------- Download ----------
    @Override
    public byte[] downloadFile(Long fileId) {
        FileMeta f = repo.findById(fileId).orElseThrow(() -> new NotFoundException("File not found"));

        // Try public URL first
        String publicUrl = f.getUrl();
        try {
            ResponseEntity<byte[]> resp = rest.exchange(publicUrl, HttpMethod.GET, new HttpEntity<>(new HttpHeaders()), byte[].class);
            if (resp.getStatusCode().is2xxSuccessful() && resp.getBody() != null) return resp.getBody();
        } catch (Exception ignored) {}

        // If not public or access denied → create signed URL via Supabase storage API
        // Use REST endpoint: POST /storage/v1/object/sign/{bucket} with JSON { "path": "...", "expiresIn": 60 }
        String signUrl = supabaseUrl + "/storage/v1/object/sign/" + f.getBucket();
        HttpHeaders headers = supabaseHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        String body = String.format("{\"path\":\"%s\", \"expiresIn\": %d}", f.getPath(), 60);
        HttpEntity<String> signReq = new HttpEntity<>(body, headers);
        try {
            ResponseEntity<java.util.Map> resp = rest.postForEntity(signUrl, signReq, java.util.Map.class);
            if (resp.getStatusCode().is2xxSuccessful() && resp.getBody() != null && resp.getBody().get("signedURL") != null) {
                String signedUrl = resp.getBody().get("signedURL").toString();
                ResponseEntity<byte[]> fileResp = rest.exchange(signedUrl, HttpMethod.GET, new HttpEntity<>(new HttpHeaders()), byte[].class);
                if (fileResp.getStatusCode().is2xxSuccessful() && fileResp.getBody() != null) return fileResp.getBody();
            }
        } catch (Exception ex) {
            throw new RuntimeException("Failed to download file: " + ex.getMessage(), ex);
        }

        throw new NotFoundException("Failed to download file");
    }

    // ---------- Helpers ----------
    private String sanitizeFilename(String name) {
        if (name == null) return "file";
        return name.replaceAll("[^a-zA-Z0-9._\\- ]", "_");
    }
    private String urlEncode(String s) {
        return URLEncoder.encode(s, StandardCharsets.UTF_8);
    }
}
