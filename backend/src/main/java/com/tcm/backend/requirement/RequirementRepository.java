package com.tcm.backend.requirement;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface RequirementRepository extends JpaRepository<Requirement, Long> {
    List<Requirement> findByProjectId(Long projectId);

    List<Requirement> findByProjectIdAndModuleId(Long projectId, Long moduleId);

    long countByProjectId(Long projectId);
}
