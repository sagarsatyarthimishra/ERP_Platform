package com.erp.lead_service.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.CreationTimestamp;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(name = "deal_followups")
@Getter
@Setter
public class DealFollowup {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private LocalDate nextDate; // date of followup
    private String startTime; // e.g., "15:30"
    @Column(columnDefinition = "text")
    private String remarks;
    private Boolean sendReminder = false;
    private Boolean reminderScheduled = false;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "deal_id")
    private Deal deal;

    @CreationTimestamp
    private LocalDateTime createdAt;
}
