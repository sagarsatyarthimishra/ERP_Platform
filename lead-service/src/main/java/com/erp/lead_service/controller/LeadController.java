package com.erp.lead_service.controller;

import com.erp.lead_service.dto.lead.LeadRequestDto;
import com.erp.lead_service.dto.lead.LeadResponseDto;
import com.erp.lead_service.service.LeadService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/leads")
@RequiredArgsConstructor
public class LeadController {

    private final LeadService leadService;

    @PostMapping
    public ResponseEntity<LeadResponseDto> createLead(
            @Valid @RequestBody LeadRequestDto dto,
            @RequestHeader(value = "Authorization", required = false) String auth) {
        return ResponseEntity.ok(leadService.createLead(dto, auth));
    }

    @GetMapping("/{id}")
    public ResponseEntity<LeadResponseDto> getLead(
            @PathVariable Long id,
            @RequestHeader(value = "Authorization", required = false) String auth) {
        return ResponseEntity.ok(leadService.getLeadById(id, auth));
    }

    @GetMapping
    public ResponseEntity<List<LeadResponseDto>> getAllLeads(
            @RequestHeader(value = "Authorization", required = false) String auth) {
        return ResponseEntity.ok(leadService.getAllLeads(auth));
    }

    @GetMapping("/my-leads")
    public ResponseEntity<List<LeadResponseDto>> getMyLeads(
            @RequestHeader(value = "Authorization", required = false) String auth) {
        return ResponseEntity.ok(leadService.getMyLeads(auth));
    }

    @PutMapping("/{id}")
    public ResponseEntity<LeadResponseDto> updateLead(
            @PathVariable Long id,
            @RequestBody LeadRequestDto dto,
            @RequestHeader(value = "Authorization", required = false) String auth) {
        return ResponseEntity.ok(leadService.updateLead(id, dto, auth));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteLead(
            @PathVariable Long id,
            @RequestHeader(value = "Authorization", required = false) String auth) {
        leadService.deleteLead(id, auth);
        return ResponseEntity.noContent().build();
    }
}
