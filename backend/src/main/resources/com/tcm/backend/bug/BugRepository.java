package com.tcm.backend.bug;

import com.tcm.common.enums.Severity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface BugRepository extends JpaRepository<Bug, Long> {
    List<Bug> findByProjectId(Long projectId);

    long countByProjectId(Long projectId);

    long countByProjectIdAndSeverity(Long projectId, Severity severity);
}
