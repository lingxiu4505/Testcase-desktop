package com.tcm.backend.testrun;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface TestRunRepository extends JpaRepository<TestRun, Long> {
    List<TestRun> findByProjectId(Long projectId);

    List<TestRun> findByProjectIdOrderByIdDesc(Long projectId);

    Optional<TestRun> findByIdAndProjectId(Long id, Long projectId);
}
