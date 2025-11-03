package com.erp.lead_service.service;

import com.erp.lead_service.client.EmployeeServiceClient;
import com.erp.lead_service.client.ClientServiceClient;
import com.erp.lead_service.dto.BulkDealOpsDto;
import com.erp.lead_service.dto.CommentRequestDto;
import com.erp.lead_service.dto.CommentResponseDto;
import com.erp.lead_service.dto.EmployeeMetaDto;
import com.erp.lead_service.dto.deal.DealRequestDto;
import com.erp.lead_service.dto.deal.DealFollowupDto;

import java.time.LocalTime;
import java.util.stream.Collectors;

import com.erp.lead_service.dto.deal.DealResponseDto;
import com.erp.lead_service.entity.*;
import com.erp.lead_service.event.LeadAutoConvertEvent;
import com.erp.lead_service.exception.ResourceNotFoundException;
import com.erp.lead_service.exception.UnauthorizedAccessException;
import com.erp.lead_service.mapper.DealMapper;
import com.erp.lead_service.repository.*;
import com.erp.lead_service.util.JwtUtil;
import feign.FeignException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;

@Service
@RequiredArgsConstructor
@Slf4j
public class DealServiceImpl implements DealService {

    private final DealRepository dealRepository;
    private final LeadRepository leadRepository;
    private final DealMapper dealMapper;
    private final EmployeeServiceClient employeeClient;
    private final JwtUtil jwtUtil;
    private final ClientServiceClient clientClient;

    private final DealTagRepository dealTagRepository;
    private final DealCommentRepository dealCommentRepository;
    private final DealEmployeeRepository dealEmployeeRepository;
    private final DealFollowUpRepository dealFollowupRepository;
    private final DealDocumentRepository dealDocumentRepository;
    private final EmployeeServiceClient employeeServiceClient;

    private final ApplicationEventPublisher eventPublisher;

    @Override
    @Transactional
    public DealResponseDto createDeal(DealRequestDto dto, String authHeader) {
        String token = extractToken(authHeader);
        String currentEmployee = jwtUtil.extractSubject(token);
        boolean isAdmin = jwtUtil.isAdmin(token);

        // Validate agent exists (if provided)
        if (dto.getDealAgent() != null) {
            validateEmployeeExists(dto.getDealAgent(), authHeader);
        }

        // Validate watchers (if any)
        if (dto.getDealWatchers() != null && !dto.getDealWatchers().isEmpty()) {
            for (String watcher : dto.getDealWatchers()) {
                validateEmployeeExists(watcher, authHeader);
            }
        }

        // Resolve lead if provided
        Lead lead = null;
        if (dto.getLeadId() != null) {
            lead = leadRepository.findById(dto.getLeadId())
                    .orElseThrow(() -> new ResourceNotFoundException("Lead not found with ID: " + dto.getLeadId()));
        }

        // Map to entity and set defaults
        Deal entity = dealMapper.toEntity(dto, lead);
        try { entity.setCreatedAt(java.time.LocalDateTime.now()); } catch (Exception ignored) {}

        // Persist
        Deal saved = dealRepository.save(entity);
        log.info("Deal created with id {}", saved.getId());

        // If the deal stage is WIN and lead exists and lead.autoConvertToClient == true
        if ("WIN".equalsIgnoreCase(saved.getDealStage()) && saved.getLead() != null
                && Boolean.TRUE.equals(saved.getLead().getAutoConvertToClient())) {
            // publish event for AFTER_COMMIT processing (so lead changes commit first)
            try {
                // IMPORTANT: pass the full authHeader (including "Bearer ...") so client-service can authorize
                eventPublisher.publishEvent(new LeadAutoConvertEvent(saved.getLead().getId(), authHeader));
                log.info("Published LeadAutoConvertEvent (from createDeal) for lead {}", saved.getLead().getId());
            } catch (Exception e) {
                log.warn("Failed to publish LeadAutoConvertEvent from createDeal for lead {}: {}", saved.getLead().getId(), e.getMessage());
            }
        }

        return dealMapper.toDto(saved);
    }

    @Override
    public DealResponseDto getDealById(Long id, String authHeader) {
        Deal deal = dealRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Deal not found"));

        return enrichDealResponseDto(deal, authHeader);
    }

    // Common enrichment method
    private DealResponseDto enrichDealResponseDto(Deal deal, String authHeader) {
        DealResponseDto dto = dealMapper.toDto(deal);
        Long id = deal.getId();

        // enrich
        dto.setTags(loadTags(id));
        dto.setComments(loadComments(id));
        dto.setAssignedEmployeesMeta(loadAssignedEmployeesMeta(id, deal, authHeader));
        dto.setFollowups(loadFollowups(id));

        // agent & watchers meta
        dto.setDealAgentMeta(buildEmployeeMeta(deal.getDealAgent(), authHeader));
        dto.setDealWatchersMeta(buildEmployeesMeta(deal.getDealWatchers(), authHeader));

        return dto;
    }

    @Override
    public List<DealResponseDto> getAllDeals(String authHeader) {
        if (!jwtUtil.isAdmin(extractToken(authHeader))) {
            throw new UnauthorizedAccessException("Only admins can access all deals");
        }

        return dealRepository.findAll().stream().map(deal -> {
            DealResponseDto dto = dealMapper.toDto(deal);
            Long id = deal.getId();

            // enrich (same as getById)
            dto.setTags(loadTags(id));
            dto.setComments(loadComments(id));
            dto.setAssignedEmployeesMeta(loadAssignedEmployeesMeta(id, deal, authHeader));
            dto.setFollowups(loadFollowups(id));

            dto.setDealAgentMeta(buildEmployeeMeta(deal.getDealAgent(), authHeader));
            dto.setDealWatchersMeta(buildEmployeesMeta(deal.getDealWatchers(), authHeader));

            return dto;
        }).collect(Collectors.toList());
    }

    @Override
    @Transactional
    public DealResponseDto updateDealStage(Long dealId, String newStage, String authHeader) {
        if (!jwtUtil.isAdmin(extractToken(authHeader))) throw new UnauthorizedAccessException("Only admins can update deal stage");

        Deal deal = dealRepository.findById(dealId).orElseThrow(() -> new ResourceNotFoundException("Deal not found"));
        String oldStage = deal.getDealStage();
        deal.setDealStage(newStage);
        Deal updated = dealRepository.save(deal);

        if ("WIN".equalsIgnoreCase(newStage) && updated.getLead() != null
                && Boolean.TRUE.equals(updated.getLead().getAutoConvertToClient())) {
            try {
                eventPublisher.publishEvent(new LeadAutoConvertEvent(updated.getLead().getId(), authHeader));
                log.info("Published LeadAutoConvertEvent (from updateDealStage) for lead {}", updated.getLead().getId());
            } catch (Exception e) {
                log.warn("Failed to publish LeadAutoConvertEvent from updateDealStage for lead {}: {}", updated.getLead().getId(), e.getMessage());
            }
        }

        log.info("Deal stage updated from {} to {} for deal ID: {}", oldStage, newStage, dealId);
        return dealMapper.toDto(updated);
    }

    @Transactional
    public DealResponseDto updateDeal(Long dealId, DealRequestDto dto, String authHeader) {
        if (!jwtUtil.isAdmin(extractToken(authHeader))) {
            throw new UnauthorizedAccessException("Only admins can update deals");
        }

        Deal deal = dealRepository.findById(dealId).orElseThrow(() -> new ResourceNotFoundException("Deal not found"));

        if (dto.getTitle() != null) deal.setTitle(dto.getTitle());
        if (dto.getPipeline() != null) deal.setPipeline(dto.getPipeline());
        if (dto.getDealStage() != null) deal.setDealStage(dto.getDealStage());
        if (dto.getDealCategory() != null) deal.setDealCategory(dto.getDealCategory());
        if (dto.getValue() != null) deal.setValue(dto.getValue());
        if (dto.getExpectedCloseDate() != null) deal.setExpectedCloseDate(dto.getExpectedCloseDate());
        if (dto.getDealAgent() != null) {
            validateEmployeeExists(dto.getDealAgent(), authHeader);
            deal.setDealAgent(dto.getDealAgent());
        }
        if (dto.getDealWatchers() != null) {
            for (String w : dto.getDealWatchers()) validateEmployeeExists(w, authHeader);
            deal.setDealWatchers(dto.getDealWatchers());
        }

        Deal updated = dealRepository.save(deal);

        if ("WIN".equalsIgnoreCase(updated.getDealStage()) && updated.getLead() != null
                && Boolean.TRUE.equals(updated.getLead().getAutoConvertToClient())) {
            try {
                eventPublisher.publishEvent(new LeadAutoConvertEvent(updated.getLead().getId(), authHeader));
                log.info("Published LeadAutoConvertEvent (from updateDeal) for lead {}", updated.getLead().getId());
            } catch (Exception e) {
                log.warn("Failed to publish LeadAutoConvertEvent from updateDeal for lead {}: {}", updated.getLead().getId(), e.getMessage());
            }
        }

        return dealMapper.toDto(updated);
    }

    @Override
    public List<DealResponseDto> getDealByLeadId(Long id, String auth) {
        if (!jwtUtil.isAdmin(extractToken(auth))) {
            throw new UnauthorizedAccessException("Only admins can access all deals");
        }

        return dealRepository.findByLeadId(id).stream().map(deal -> {
            DealResponseDto dto = dealMapper.toDto(deal);
            Long id1 = deal.getId();

            // enrich (same as getById)
            dto.setTags(loadTags(id1));
            dto.setComments(loadComments(id1));
            dto.setAssignedEmployeesMeta(loadAssignedEmployeesMeta(id1, deal, auth));
            dto.setFollowups(loadFollowups(id1));

            dto.setDealAgentMeta(buildEmployeeMeta(deal.getDealAgent(), auth));
            dto.setDealWatchersMeta(buildEmployeesMeta(deal.getDealWatchers(), auth));

            return dto;
        }).collect(Collectors.toList());
    }

    @Transactional
    public DealResponseDto applyBulkOperations(Long dealId, BulkDealOpsDto dto, String authHeader) {
        if (!jwtUtil.isAdmin(extractToken(authHeader))) {
            throw new UnauthorizedAccessException("Only admins can add it into deals");
        }
        Deal deal = dealRepository.findById(dealId).orElseThrow(() -> new ResourceNotFoundException("Deal not found"));

        if (dto.getTags() != null) {
            for (String t : dto.getTags()) {
                DealTag tag = new DealTag();
                tag.setDeal(deal);
                tag.setTagName(t);
                dealTagRepository.save(tag);
            }
        }

        if (dto.getEmployeeIds() != null) {
            for (String emp : dto.getEmployeeIds()) {
                if (!dealEmployeeRepository.existsByDealIdAndEmployeeId(dealId, emp)) {
                    DealEmployee de = new DealEmployee();
                    de.setDeal(deal);
                    de.setEmployeeId(emp);
                    dealEmployeeRepository.save(de);
                }
            }
        }

        if (dto.getComments() != null) {
            String token = extractToken(authHeader);
            String current = jwtUtil.extractSubject(token);
            for (CommentRequestDto c : dto.getComments()) {
                DealComment dc = new DealComment();
                dc.setDeal(deal);
                dc.setCommentText(c.getCommentText());
                dc.setEmployeeId(current);
                dealCommentRepository.save(dc);
            }
        }

        return getDealById(dealId, authHeader);
    }

    private void validateEmployeeExists(String employeeId, String authHeader) {
        try {
            Boolean exists = employeeClient.checkEmployeeExists(employeeId, authHeader);
            if (exists == null || !exists) throw new ResourceNotFoundException("Employee not found: " + employeeId);
        } catch (FeignException.NotFound e) {
            throw new ResourceNotFoundException("Employee not found: " + employeeId);
        } catch (FeignException e) {
            log.error("Feign error validating employee {}: status={}, body={}", employeeId, e.status(), safeContent(e));
            throw new RuntimeException("Error validating employee: " + e.getMessage());
        }
    }

    private String safeContent(FeignException e) {
        try { return e.contentUTF8(); } catch (Exception ex) { return "<no content>"; }
    }

    private String extractToken(String authHeader) {
        if (authHeader == null) return null;
        if (authHeader.startsWith("Bearer ")) return authHeader.substring(7);
        return authHeader;
    }

    // ---------- Helpers (NEW) ----------
    private EmployeeMetaDto buildEmployeeMeta(String employeeId, String authHeader) {
        if (employeeId == null) return null;
        try {
            var emp = employeeClient.getEmployeeById(employeeId, authHeader);
            if (emp == null) return null;
            EmployeeMetaDto em = new EmployeeMetaDto();
            em.setEmployeeId(emp.getEmployeeId());
            em.setName(emp.getName());
            em.setDesignation(emp.getDesignationName());
            em.setDepartment(emp.getDepartmentName());
            em.setProfileUrl(emp.getProfilePictureUrl());
            return em;
        } catch (Exception e) {
            log.warn("Unable to fetch employee {} metadata: {}", employeeId, e.getMessage());
            return null;
        }
    }
    private List<EmployeeMetaDto> buildEmployeesMeta(List<String> employeeIds, String authHeader) {
        if (employeeIds == null || employeeIds.isEmpty()) return List.of();
        List<EmployeeMetaDto> out = new ArrayList<>();
        for (String id : employeeIds) {
            EmployeeMetaDto m = buildEmployeeMeta(id, authHeader);
            if (m != null) out.add(m);
        }
        return out;
    }
    private List<String> loadTags(Long dealId) {
        return dealTagRepository.findByDealId(dealId)
                .stream().map(DealTag::getTagName).collect(Collectors.toList());
    }
    private List<CommentResponseDto> loadComments(Long dealId) {
        return dealCommentRepository.findByDealIdOrderByCreatedAtDesc(dealId)
                .stream().map(c -> {
                    CommentResponseDto cr = new CommentResponseDto();
                    cr.setId(c.getId());
                    cr.setEmployeeId(c.getEmployeeId());
                    cr.setCommentText(c.getCommentText());
                    cr.setCreatedAt(c.getCreatedAt());
                    return cr;
                }).collect(Collectors.toList());
    }
    private List<EmployeeMetaDto> loadAssignedEmployeesMeta(Long dealId, Deal deal, String authHeader) {
        Set<String> allEmpIds = new HashSet<>();
        if (deal.getDealWatchers() != null) allEmpIds.addAll(deal.getDealWatchers());
        allEmpIds.addAll(
                dealEmployeeRepository.findByDealId(dealId)
                        .stream().map(DealEmployee::getEmployeeId)
                        .collect(Collectors.toSet())
        );
        List<EmployeeMetaDto> meta = new ArrayList<>();
        for (String eid : allEmpIds) {
            EmployeeMetaDto m = buildEmployeeMeta(eid, authHeader);
            if (m != null) meta.add(m);
        }
        return meta;
    }
    private List<DealFollowupDto> loadFollowups(Long dealId) {
        return dealFollowupRepository.findByDealIdOrderByNextDateAsc(dealId)
                .stream()
                .map(f -> {
                    DealFollowupDto d = new DealFollowupDto();
                    d.setId(f.getId());
                    d.setId(f.getDeal().getId());
                    d.setNextDate(f.getNextDate());
                    d.setStartTime(LocalTime.parse(f.getStartTime()));
                    d.setRemarks(f.getRemarks());
                    d.setSendReminder(Boolean.TRUE.equals(f.getSendReminder()));
                    d.setReminderSent(Boolean.TRUE.equals(f.getReminderScheduled()));
                    d.setCreatedAt(f.getCreatedAt());
                    return d;
                }).collect(Collectors.toList());
    }
}
