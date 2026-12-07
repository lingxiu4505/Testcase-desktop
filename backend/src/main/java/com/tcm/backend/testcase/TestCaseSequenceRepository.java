package com.tcm.backend.testcase;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

import java.util.Optional;

public interface TestCaseSequenceRepository extends JpaRepository<TestCaseSequence, Long> {

    /** SELECT ... FOR UPDATE: giu khoa den het transaction cua nguoi tao Test Case. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select s from TestCaseSequence s where s.projectId = :projectId")
    Optional<TestCaseSequence> findForUpdate(Long projectId);

    /** Tao dong bo dem neu chua co; 2 nguoi cung tao lan dau thi 1 lenh bi bo qua (khong loi trung khoa). */
    @Modifying
    @Query(value = "INSERT IGNORE INTO test_case_sequences (project_id, next_value) VALUES (:projectId, :nextValue)",
            nativeQuery = true)
    void insertIfAbsent(Long projectId, long nextValue);
}
