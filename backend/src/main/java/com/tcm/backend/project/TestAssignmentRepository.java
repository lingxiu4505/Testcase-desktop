package com.tcm.backend.project;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface TestAssignmentRepository extends JpaRepository<TestAssignment, Long> {
    List<TestAssignment> findByProjectId(Long projectId);

    List<TestAssignment> findByProjectIdOrderByDueDateAscIdAsc(Long projectId);

    boolean existsByModuleId(Long moduleId);
}
