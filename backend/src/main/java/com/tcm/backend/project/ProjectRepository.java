package com.tcm.backend.project;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;

public interface ProjectRepository extends JpaRepository<Project, Long> {

    @Query("select distinct p from Project p left join p.members m where p.owner.id = :userId or m.id = :userId")
    List<Project> findAccessibleBy(Long userId);

    @Query("select count(p) > 0 from Project p left join p.members m "
            + "where p.id = :projectId and (p.owner.id = :userId or m.id = :userId)")
    boolean isOwnerOrMember(Long projectId, Long userId);

    boolean existsByCode(String code);

    boolean existsByCodeAndIdNot(String code, Long id);
}
