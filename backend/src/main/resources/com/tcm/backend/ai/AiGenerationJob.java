package com.tcm.backend.ai;

import com.tcm.backend.project.Project;
import com.tcm.backend.requirement.Requirement;
import com.tcm.backend.shared.BaseEntity;
import com.tcm.backend.user.User;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

/** Nhat ky moi lan goi AI - phuc vu truy vet va bao cao do an. */
@Getter
@Setter
@Entity
@Table(name = "ai_generation_jobs")
public class AiGenerationJob extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "project_id")
    private Project project;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "requirement_id")
    private Requirement requirement;

    @Column(nullable = false, length = 20)
    private String provider;

    @Column(nullable = false, length = 60)
    private String model;

    @Column(nullable = false, length = 200)
    private String techniques;

    @Column(nullable = false, columnDefinition = "MEDIUMTEXT")
    private String prompt;

    @Column(name = "raw_response", columnDefinition = "MEDIUMTEXT")
    private String rawResponse;

    @Column(nullable = false, length = 15)
    private String status;

    @Column(name = "error_message", columnDefinition = "TEXT")
    private String errorMessage;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "created_by")
    private User createdBy;
}
