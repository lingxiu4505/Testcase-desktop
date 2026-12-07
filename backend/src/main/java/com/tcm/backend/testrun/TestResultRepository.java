package com.tcm.backend.testrun;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface TestResultRepository extends JpaRepository<TestResult, Long> {
    List<TestResult> findByTestRunId(Long testRunId);

    List<TestResult> findByTestCaseIdOrderByExecutedAtDesc(Long testCaseId);
}
