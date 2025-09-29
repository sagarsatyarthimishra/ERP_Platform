package com.erp.project_service.entity;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDate;
import java.util.HashSet;
import java.util.Set;

@Entity
@Table(name = "recurring_tasks", indexes = {
        @Index(name = "idx_recurring_project", columnList = "project_id")
})
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class RecurringTask extends BaseAuditable {

    @Column(name = "title", nullable = false)
    private String title;

    @Column(name = "project_id", nullable = false)
    private Long projectId;

    @Column(name = "category")
    private String category;

    @Column(name = "start_date")
    private LocalDate startDate;

    @Column(name = "due_date")
    private LocalDate dueDate;

    @Column(name = "no_due_date")
    private boolean noDueDate;

    @Column(name = "status_id")
    private Long statusId;

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "recurring_task_assigned_employees", joinColumns = @JoinColumn(name = "recurring_task_id"))
    @Column(name = "employee_id", length = 50)
    private Set<String> assignedEmployeeIds = new HashSet<>();

    @Column(name = "description", columnDefinition = "TEXT")
    private String description;

    @Column(name = "milestone_id")
    private Long milestoneId;

    @Enumerated(EnumType.STRING)
    @Column(name = "priority", length = 20)
    private TaskPriority priority = TaskPriority.MEDIUM;

    @Column(name = "is_private")
    private boolean isPrivate = false;

    // recurrence specific
    @Column(name = "repeat_flag")
    private boolean repeatFlag = false;

    @Column(name = "repeat_every")
    private Integer repeatEvery; // number of units

    @Enumerated(EnumType.STRING)
    @Column(name = "repeat_unit", length = 10)
    private RepeatUnit repeatUnit;

    @Column(name = "cycle")
    private Integer cycle; // number of times to repeat; null or 0 => infinite or controlled by status

    @Enumerated(EnumType.STRING)
    @Column(name = "recurring_status", length = 20)
    private RecurringStatus recurringStatus = RecurringStatus.ACTIVE;

    // additional fields: labels many-to-many like Task if needed (omitted for brevity, can be added)
    // inside RecurringTask.java (add near other collections)
    @ManyToMany
    @JoinTable(
            name = "recurring_task_labels",
            joinColumns = @JoinColumn(name = "recurring_task_id"),
            inverseJoinColumns = @JoinColumn(name = "label_id")
    )
    private Set<Label> labels = new HashSet<>();

    @Column(name = "is_dependent")
    private boolean isDependent = false;

    @Column(name = "dependent_task_id")
    private Long dependentTaskId;

    @Column(name = "time_estimate_minutes")
    private Integer timeEstimateMinutes;

    @Column(name = "status_enum", length = 20)
    private String statusEnum = "WAITING";

    @Column(name = "last_generated_at")
    private java.time.Instant lastGeneratedAt;

}
