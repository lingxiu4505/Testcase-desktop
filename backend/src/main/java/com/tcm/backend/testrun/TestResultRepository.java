package com.tcm.backend.testrun;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface TestResultRepository extends JpaRepository<TestResult, Long> {
    List<TestResult> findByTestRunId(Long testRunId);

    List<TestResult> findByTestCaseIdOrderByExecutedAtDesc(Long testCaseId);

    List<TestResult> findByTestRunIdOrderByIdAsc(Long testRunId);

    List<TestResult> findByTestRunProjectId(Long projectId);

    /** Lich su thuc thi: chi cac lan da chay that (co executedAt), moi nhat truoc. */
    List<TestResult> findByTestCaseIdAndExecutedAtIsNotNullOrderByExecutedAtDescIdDesc(Long testCaseId);
}
