package com.erp.lead_service.service;

import com.erp.lead_service.dto.FollowupRequestDto;
import com.erp.lead_service.dto.FollowupResponseDto;
import com.erp.lead_service.entity.Deal;
import com.erp.lead_service.entity.DealFollowUp;
import com.erp.lead_service.exception.ResourceNotFoundException;
import com.erp.lead_service.exception.UnauthorizedAccessException;
import com.erp.lead_service.mapper.FollowupMapper;
import com.erp.lead_service.repository.DealFollowUpRepository;
import com.erp.lead_service.repository.DealRepository;
import com.erp.lead_service.util.JwtUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class DealFollowupServiceImpl implements DealFollowupService {

    private final DealRepository dealRepository;
    private final DealFollowUpRepository followupRepository;
    private final ReminderSchedulerService reminderScheduler;
    private final JwtUtil jwtUtil;
    private final FollowupMapper followupMapper; // Mapper add karen

    @Override
    @Transactional
    public FollowupResponseDto addFollowup(Long dealId, FollowupRequestDto dto, String authHeader) {
        String token = extractToken(authHeader);
        if (!jwtUtil.isAdmin(token)) {
            throw new UnauthorizedAccessException("Only admins can add followups to deals");
        }

        Deal deal = dealRepository.findById(dealId)
                .orElseThrow(() -> new ResourceNotFoundException("Deal not found"));

        DealFollowUp followup = new DealFollowUp();
        followup.setDeal(deal);
        followup.setNextDate(dto.getNextDate());
        followup.setStartTime(dto.getStartTime());
        followup.setRemarks(dto.getRemarks());
        followup.setSendReminder(dto.getSendReminder() != null ? dto.getSendReminder() : false);

        DealFollowUp saved = followupRepository.save(followup);

        if (Boolean.TRUE.equals(saved.getSendReminder())) {
            reminderScheduler.scheduleFollowupReminder(saved, authHeader);
            saved.setReminderScheduled(true);
            followupRepository.save(saved);
        }

        return followupMapper.toDto(saved); // DTO return karen
    }

    @Override
    public List<FollowupResponseDto> listFollowups(Long dealId, String authHeader) {
        String token = extractToken(authHeader);
        if (!jwtUtil.isAdmin(token)) {
            throw new UnauthorizedAccessException("Only admins can view followups");
        }

        List<DealFollowUp> followups = followupRepository.findByDealIdOrderByNextDateAsc(dealId);
        return followups.stream()
                .map(followupMapper::toDto)
                .collect(Collectors.toList()); // DTO list return karen
    }

    @Override
    @Transactional
    public void deleteFollowup(Long dealId, Long followupId, String authHeader) {
        String token = extractToken(authHeader);
        if (!jwtUtil.isAdmin(token)) {
            throw new UnauthorizedAccessException("Only admins can delete followups");
        }

        DealFollowUp followup = followupRepository.findById(followupId)
                .orElseThrow(() -> new ResourceNotFoundException("Followup not found"));

        if (followup.getDeal() == null || !followup.getDeal().getId().equals(dealId)) {
            throw new ResourceNotFoundException("Followup not found for this deal");
        }

        followupRepository.delete(followup);
    }

    private String extractToken(String authHeader) {
        if (authHeader == null) return null;
        return authHeader.startsWith("Bearer ") ? authHeader.substring(7) : authHeader;
    }
}