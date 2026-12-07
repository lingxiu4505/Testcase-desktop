package com.tcm.backend.bug;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface BugHistoryRepository extends JpaRepository<BugHistory, Long> {
    List<BugHistory> findByBugIdOrderByChangedAtAsc(Long bugId);

    /** Lich su theo thu tu thoi gian; cung thoi diem thi theo thu tu ghi. */
    List<BugHistory> findByBugIdOrderByChangedAtAscIdAsc(Long bugId);
}
