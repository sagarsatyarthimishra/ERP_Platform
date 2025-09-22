package com.erp.admin_service.controller;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;
import org.springframework.web.reactive.function.BodyInserters;
import org.springframework.web.reactive.function.client.WebClient;
import org.springframework.web.multipart.MultipartFile;

import java.util.Map;

@RestController
@RequestMapping("/admin")
public class AdminController {

    private final WebClient webClient;
    private final ParameterizedTypeReference<Map<String, ?>> mapTypeRef =
            new ParameterizedTypeReference<>() {};

    public AdminController(WebClient.Builder builder) {
        this.webClient = builder.baseUrl("http://localhost:8080").build();
    }

    // Helper to read incoming auth
    private String incomingAuth() {
        ServletRequestAttributes sra = (ServletRequestAttributes) RequestContextHolder.getRequestAttributes();
        if (sra == null) return null;
        HttpServletRequest req = sra.getRequest();
        return req.getHeader(HttpHeaders.AUTHORIZATION);
    }

    @GetMapping("/health")
    public ResponseEntity<?> health() {
        return ResponseEntity.ok(Map.of("status", "UP"));
    }

    // ✅ Get employees list
    @GetMapping("/employees")
    public ResponseEntity<?> employees(@RequestParam(required=false) Integer page,
                                       @RequestParam(required=false) Integer size,
                                       @RequestParam(required=false) String search) {
        try {
            String uri = "/employee";
            StringBuilder q = new StringBuilder();
            if (page != null) appendQuery(q, "page", page.toString());
            if (size != null) appendQuery(q, "size", size.toString());
            if (search != null && !search.isBlank()) appendQuery(q, "search", search);

            String auth = incomingAuth();

            WebClient.RequestHeadersSpec<?> req = webClient.get().uri(uri + q);
            if (auth != null && !auth.isBlank()) req = req.header(HttpHeaders.AUTHORIZATION, auth);

            Map<String, ?> upstream = req.retrieve().bodyToMono(mapTypeRef).block();
            return ResponseEntity.ok(upstream);
        } catch (Exception ex) {
            return ResponseEntity.status(500).body(Map.of("error", "admin_employees_failed", "detail", ex.getMessage()));
        }
    }

    // ✅ Invite employee
    @PostMapping(value = "/invite", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<?> invite(@RequestPart("payload") String payloadJson,
                                    @RequestPart(value="avatar", required=false) MultipartFile avatar) {
        try {
            LinkedMultiValueMap<String, Object> multipart = new LinkedMultiValueMap<>();
            multipart.add("payload", payloadJson);

            if (avatar != null && !avatar.isEmpty()) {
                ByteArrayResource resource = new ByteArrayResource(avatar.getBytes()) {
                    @Override public String getFilename() { return avatar.getOriginalFilename(); }
                    @Override public long contentLength() { return avatar.getSize(); }
                };
                multipart.add("avatar", resource);
            }

            String auth = incomingAuth();

            var resp = webClient.post()
                    .uri("/employee")
                    .headers(h -> { if (auth != null && !auth.isBlank()) h.set(HttpHeaders.AUTHORIZATION, auth); })
                    .contentType(MediaType.MULTIPART_FORM_DATA)
                    .body(BodyInserters.fromMultipartData(multipart))
                    .retrieve()
                    .bodyToMono(Object.class)
                    .block();

            return ResponseEntity.ok(resp);
        } catch (Exception ex) {
            return ResponseEntity.status(500).body(Map.of("error", "admin_invite_failed", "detail", ex.getMessage()));
        }
    }

    // ✅ Export employees (CSV)
    @GetMapping("/employees/export")
    public ResponseEntity<?> export() {
        try {
            String auth = incomingAuth();
            String csv = webClient.get()
                    .uri("/employee/export")
                    .headers(h -> { if (auth != null && !auth.isBlank()) h.set(HttpHeaders.AUTHORIZATION, auth); })
                    .accept(MediaType.TEXT_PLAIN)
                    .retrieve()
                    .bodyToMono(String.class)
                    .block();
            return ResponseEntity.ok().contentType(MediaType.TEXT_PLAIN).body(csv);
        } catch (Exception ex) {
            return ResponseEntity.status(500).body(Map.of("error", "admin_export_failed", "detail", ex.getMessage()));
        }
    }

    // ✅ Update profile (Admin proxy → Employee-service)
    @PutMapping(value="/employees/{id}", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<?> updateProfileProxy(@PathVariable Long id,
                                                @RequestPart(value="payload", required=false) String payloadJson,
                                                @RequestPart(value="avatar", required=false) MultipartFile avatar) {
        try {
            org.springframework.http.client.MultipartBodyBuilder builder = new org.springframework.http.client.MultipartBodyBuilder();

            if (payloadJson != null) {
                builder.part("payload", payloadJson)
                        .contentType(MediaType.TEXT_PLAIN);
            }

            if (avatar != null && !avatar.isEmpty()) {
                ByteArrayResource resource = new ByteArrayResource(avatar.getBytes()) {
                    @Override public String getFilename() { return avatar.getOriginalFilename(); }
                    @Override public long contentLength() { return avatar.getSize(); }
                };
                builder.part("avatar", resource)
                        .contentType(MediaType.parseMediaType(avatar.getContentType()));
            }

            String auth = incomingAuth();

            var resp = webClient.put()
                    .uri("/employee/" + id)
                    .headers(h -> {
                        if (auth != null && !auth.isBlank()) h.set(HttpHeaders.AUTHORIZATION, auth);
                    })
                    .contentType(MediaType.MULTIPART_FORM_DATA)
                    .body(BodyInserters.fromMultipartData(builder.build()))
                    .retrieve()
                    .bodyToMono(Object.class)
                    .block();

            return ResponseEntity.ok(resp);

        } catch (Exception ex) {
            return ResponseEntity.status(500)
                    .body(Map.of("error", "admin_update_profile_failed", "detail", ex.getMessage()));
        }
    }



    // ✅ Update role
    @PutMapping("/employees/{id}/role")
    public ResponseEntity<?> updateRoleProxy(@PathVariable Long id, @RequestBody Map<String, String> body) {
        try {
            String auth = incomingAuth();
            var resp = webClient.put()
                    .uri("/employee/" + id + "/role")
                    .headers(h -> { if (auth != null && !auth.isBlank()) h.set(HttpHeaders.AUTHORIZATION, auth); })
                    .contentType(MediaType.APPLICATION_JSON)
                    .bodyValue(body)
                    .retrieve()
                    .bodyToMono(Object.class)
                    .block();
            return ResponseEntity.ok(resp);
        } catch (Exception ex) {
            return ResponseEntity.status(500)
                    .body(Map.of("error", "admin_update_role_failed", "detail", ex.getMessage()));
        }
    }

    // ✅ Delete employee
    @DeleteMapping("/employees/{id}")
    public ResponseEntity<?> deleteEmployeeProxy(@PathVariable Long id) {
        try {
            String auth = incomingAuth();
            var resp = webClient.delete()
                    .uri("/employee/" + id)
                    .headers(h -> { if (auth != null && !auth.isBlank()) h.set(HttpHeaders.AUTHORIZATION, auth); })
                    .retrieve()
                    .bodyToMono(Object.class)
                    .block();
            return ResponseEntity.ok(resp);
        } catch (Exception ex) {
            return ResponseEntity.status(500).body(Map.of("error", "admin_delete_failed", "detail", ex.getMessage()));
        }
    }

    // Helper for query string
    private void appendQuery(StringBuilder sb, String key, String value) {
        if (sb.length() == 0) sb.append("?");
        else sb.append("&");
        sb.append(key).append("=").append(value);
    }
}
