package com.tcm.backend.testcase;

import com.tcm.common.enums.TestStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface TestCaseRepository extends JpaRepository<TestCase, Long>, JpaSpecificationExecutor<TestCase> {

    List<TestCase> findByProjectId(Long projectId);

    Optional<TestCase> findByIdAndProjectId(Long id, Long projectId);

    List<TestCase> findByProjectIdAndIdIn(Long projectId, Collection<Long> ids);

    boolean existsByProjectIdAndCode(Long projectId, String code);

    long countByProjectId(Long projectId);

    long countByProjectIdAndStatus(Long projectId, TestStatus status);

    long countByRequirementId(Long requirementId);

    @Query("select count(distinct tc.requirement.id) from TestCase tc where tc.project.id = :projectId")
    long countCoveredRequirements(Long projectId);

    @Query("select count(tc) from TestCase tc where tc.project.id = :projectId")
    long nextSequence(Long projectId);
}
