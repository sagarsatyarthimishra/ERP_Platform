package com.erp.lead_service.service;

import com.erp.lead_service.dto.lead.LeadRequestDto;
import com.erp.lead_service.dto.lead.LeadResponseDto;

import java.util.List;

public interface LeadService {
    LeadResponseDto createLead(LeadRequestDto dto, String authHeader);
    LeadResponseDto getLeadById(Long id, String authHeader);
    List<LeadResponseDto> getAllLeads(String authHeader);
    List<LeadResponseDto> getMyLeads(String authHeader);
    LeadResponseDto updateLead(Long id, LeadRequestDto dto, String authHeader);
    void deleteLead(Long id, String authHeader);
}
