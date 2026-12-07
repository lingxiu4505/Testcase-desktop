package com.tcm.backend.bug;

import com.tcm.common.enums.BugStatus;
import com.tcm.common.enums.Severity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Optional;

public interface BugRepository extends JpaRepository<Bug, Long> {
    List<Bug> findByProjectId(Long projectId);

    long countByProjectId(Long projectId);

    long countByProjectIdAndSeverity(Long projectId, Severity severity);

    Optional<Bug> findByIdAndProjectId(Long id, Long projectId);

    boolean existsByProjectIdAndCode(Long projectId, String code);

    /** Danh sach loi cua du an, moi bo loc null = bo qua. Loi moi nhat len dau. */
    @Query("select b from Bug b where b.project.id = :projectId"
            + " and (:status is null or b.status = :status)"
            + " and (:severity is null or b.severity = :severity)"
            + " and (:assigneeId is null or b.assignee.id = :assigneeId)"
            + " order by b.id desc")
    List<Bug> search(Long projectId, BugStatus status, Severity severity, Long assigneeId);
}
