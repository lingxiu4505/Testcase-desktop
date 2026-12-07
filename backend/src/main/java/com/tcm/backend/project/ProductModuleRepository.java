package com.tcm.backend.project;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ProductModuleRepository extends JpaRepository<ProductModule, Long> {
    List<ProductModule> findByProjectId(Long projectId);

    boolean existsByParentId(Long parentId);
}
