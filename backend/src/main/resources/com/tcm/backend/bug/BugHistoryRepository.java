package com.tcm.backend.bug;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface BugHistoryRepository extends JpaRepository<BugHistory, Long> {
    List<BugHistory> findByBugIdOrderByChangedAtAsc(Long bugId);
}
