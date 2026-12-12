package com.tcm.backend.project;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface ProductModuleRepository extends JpaRepository<ProductModule, Long> {
    List<ProductModule> findByProjectId(Long projectId);

    boolean existsByParentId(Long parentId);

    /*
     * Go moi tham chieu toi module cua 1 du an, dung truoc khi xoa du an.
     * Khoa ngoai module_id (V1) khong co ON DELETE, ma MySQL cascade xoa bang modules
     * co the chay truoc requirements/test_cases -> loi khoa ngoai (HTTP 500).
     */

    @Modifying
    @Query(value = "UPDATE requirements SET module_id = NULL WHERE project_id = :projectId", nativeQuery = true)
    void detachRequirements(@Param("projectId") Long projectId);

    @Modifying
    @Query(value = "UPDATE test_cases SET module_id = NULL WHERE project_id = :projectId", nativeQuery = true)
    void detachTestCases(@Param("projectId") Long projectId);

    @Modifying
    @Query(value = "UPDATE test_assignments SET module_id = NULL WHERE project_id = :projectId", nativeQuery = true)
    void detachAssignments(@Param("projectId") Long projectId);

    @Modifying
    @Query(value = "UPDATE modules SET parent_id = NULL WHERE project_id = :projectId", nativeQuery = true)
    void detachParents(@Param("projectId") Long projectId);
}
