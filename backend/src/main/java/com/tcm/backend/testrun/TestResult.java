package com.tcm.backend.testrun;

import com.tcm.backend.shared.BaseEntity;
import com.tcm.backend.testcase.TestCase;
import com.tcm.backend.user.User;
import com.tcm.common.enums.TestStatus;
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

import java.time.Instant;

/** Ket qua thuc thi 1 Test Case trong 1 Test Run - giu lai lam lich su kiem thu. */
@Getter
@Setter
@Entity
@Table(name = "test_results")
public class TestResult extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "test_run_id")
    private TestRun testRun;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "test_case_id")
    private TestCase testCase;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "tester_id")
    private User tester;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    private TestStatus status = TestStatus.NOT_RUN;

    @Column(name = "actual_result", columnDefinition = "TEXT")
    private String actualResult;

    @Column(columnDefinition = "TEXT")
    private String note;

    @Column(name = "executed_at")
    private Instant executedAt;
}
