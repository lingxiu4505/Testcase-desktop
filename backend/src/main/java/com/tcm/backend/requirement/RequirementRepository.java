package com.tcm.backend.requirement;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface RequirementRepository extends JpaRepository<Requirement, Long> {
    List<Requirement> findByProjectId(Long projectId);

    List<Requirement> findByProjectIdOrderByCodeAsc(Long projectId);

    List<Requirement> findByProjectIdAndModuleId(Long projectId, Long moduleId);

    List<Requirement> findByProjectIdAndModuleIdOrderByCodeAsc(Long projectId, Long moduleId);

    Optional<Requirement> findByIdAndProjectId(Long id, Long projectId);

    boolean existsByProjectIdAndCode(Long projectId, String code);

    long countByProjectId(Long projectId);
}
