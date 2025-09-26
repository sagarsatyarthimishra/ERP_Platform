package com.erp.lead_service.service;

import com.erp.lead_service.dto.lead.LeadNoteRequestDto;
import com.erp.lead_service.dto.lead.LeadNoteDto;
import com.erp.lead_service.entity.Lead;
import com.erp.lead_service.entity.LeadNote;
import com.erp.lead_service.entity.NoteType;
import com.erp.lead_service.exception.ResourceNotFoundException;
import com.erp.lead_service.exception.UnauthorizedAccessException;
import com.erp.lead_service.repository.LeadNoteRepository;
import com.erp.lead_service.repository.LeadRepository;
import com.erp.lead_service.service.LeadNoteService;
import com.erp.lead_service.util.JwtUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class LeadNoteServiceImpl implements LeadNoteService {

    private final LeadNoteRepository leadNoteRepository;
    private final LeadRepository leadRepository;
    private final JwtUtil jwtUtil;

    @Override
    public LeadNoteDto addNoteToLead(Long leadId, LeadNoteRequestDto dto, String authHeader) {
        if (!jwtUtil.isAdmin(authHeader.substring(7))) {
            throw new UnauthorizedAccessException("Only admins can add notes to leads");
        }

        Lead lead = leadRepository.findById(leadId)
                .orElseThrow(() -> new ResourceNotFoundException("Lead not found"));

        String currentEmployeeId = jwtUtil.extractSubject(authHeader.substring(7));

        LeadNote note = LeadNote.builder()
                .lead(lead)
                .noteTitle(dto.getNoteTitle())
                .noteType(NoteType.valueOf(dto.getNoteType().toUpperCase()))
                .noteDetails(dto.getNoteDetails())
                .createdBy(currentEmployeeId)
                .createdAt(LocalDateTime.now())
                .build();

        LeadNote savedNote = leadNoteRepository.save(note);
        return mapToDto(savedNote);
    }

    @Override
    public List<LeadNoteDto> getNotesByLead(Long leadId, String authHeader) {
        if (!jwtUtil.isAdmin(authHeader.substring(7))) {
            throw new UnauthorizedAccessException("Only admins can Get notes by lead");
        }
        Lead lead = leadRepository.findById(leadId)
                .orElseThrow(() -> new ResourceNotFoundException("Lead not found"));

        checkLeadAccess(lead, authHeader);

        List<LeadNote> notes = leadNoteRepository.findByLeadIdOrderByCreatedAtDesc(leadId);
        return notes.stream()
                .map(this::mapToDto)
                .collect(Collectors.toList());
    }

    @Override
    public void deleteNote(Long leadId, Long noteId, String authHeader) {
        if (!jwtUtil.isAdmin(authHeader.substring(7))) {
            throw new UnauthorizedAccessException("Only admins can delete notes");
        }
        List<LeadNote> notes = leadNoteRepository.findByLeadIdOrderByCreatedAtDesc(leadId);
        if (notes.isEmpty()) {
            throw new ResourceNotFoundException("Note not found of this lead");
        }
        LeadNote note = leadNoteRepository.findById(noteId)
                .orElseThrow(() -> new ResourceNotFoundException("Note not found"));

        leadNoteRepository.delete(note);
    }

    @Override
    public LeadNoteDto updateNote(Long leadId, Long noteId, LeadNoteRequestDto dto, String authHeader) {
        if (!jwtUtil.isAdmin(authHeader.substring(7))) {
            throw new UnauthorizedAccessException("Only admins can update notes");
        }
        List<LeadNote> notes = leadNoteRepository.findByLeadIdOrderByCreatedAtDesc(leadId);
        if (notes.isEmpty()) {
            throw new ResourceNotFoundException("Note not found of this lead");
        }
        LeadNote note = leadNoteRepository.findById(noteId)
                .orElseThrow(() -> new ResourceNotFoundException("Note not found"));

        if (dto.getNoteTitle() != null) note.setNoteTitle(dto.getNoteTitle());
        if (dto.getNoteType() != null) note.setNoteType(NoteType.valueOf(dto.getNoteType().toUpperCase()));
        if (dto.getNoteDetails() != null) note.setNoteDetails(dto.getNoteDetails());

        LeadNote updatedNote = leadNoteRepository.save(note);
        return mapToDto(updatedNote);
    }

    private LeadNoteDto mapToDto(LeadNote note) {
        LeadNoteDto dto = new LeadNoteDto();
        dto.setId(note.getId());
        dto.setNoteTitle(note.getNoteTitle());
        dto.setNoteType(note.getNoteType().name());
        dto.setNoteDetails(note.getNoteDetails());
        dto.setCreatedBy(note.getCreatedBy());
        dto.setCreatedAt(note.getCreatedAt());
        return dto;
    }

    private void checkLeadAccess(Lead lead, String authHeader) {
        String currentEmployeeId = jwtUtil.extractSubject(authHeader.substring(7));
        boolean isAdmin = jwtUtil.isAdmin(authHeader.substring(7));

        if (!isAdmin && !lead.getLeadOwner().equals(currentEmployeeId) &&
                !lead.getAddedBy().equals(currentEmployeeId)) {
            throw new UnauthorizedAccessException("You don't have permission to access this lead's notes");
        }
    }
}