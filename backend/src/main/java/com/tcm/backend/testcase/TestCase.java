package com.tcm.backend.testcase;

import com.tcm.backend.project.ProductModule;
import com.tcm.backend.project.Project;
import com.tcm.backend.requirement.Requirement;
import com.tcm.backend.shared.BaseEntity;
import com.tcm.backend.user.User;
import com.tcm.common.enums.Priority;
import com.tcm.common.enums.ReviewStatus;
import com.tcm.common.enums.TestCaseOrigin;
import com.tcm.common.enums.TestCaseType;
import com.tcm.common.enums.TestStatus;
import com.tcm.common.enums.TestTechnique;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Entity
@Table(name = "test_cases")
public class TestCase extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "project_id")
    private Project project;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "module_id")
    private ProductModule module;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "requirement_id")
    private Requirement requirement;

    @Column(nullable = false, length = 30)
    private String code;

    @Column(nullable = false)
    private String name;

    @Column(columnDefinition = "TEXT")
    private String precondition;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String steps;

    @Column(name = "test_data", columnDefinition = "TEXT")
    private String testData;

    @Column(name = "expected_result", nullable = false, columnDefinition = "TEXT")
    private String expectedResult;

    @Column(name = "actual_result", columnDefinition = "TEXT")
    private String actualResult;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    private Priority priority = Priority.MEDIUM;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    private TestStatus status = TestStatus.NOT_RUN;

    @Enumerated(EnumType.STRING)
    @Column(length = 10)
    private TestCaseType type;

    @Enumerated(EnumType.STRING)
    @Column(length = 30)
    private TestTechnique technique;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 15)
    private TestCaseOrigin origin = TestCaseOrigin.MANUAL;

    @Enumerated(EnumType.STRING)
    @Column(name = "review_status", nullable = false, length = 10)
    private ReviewStatus reviewStatus = ReviewStatus.APPROVED;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "assignee_id")
    private User assignee;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "created_by")
    private User createdBy;
}
