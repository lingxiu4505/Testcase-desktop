package com.tcm.backend.report;

import com.tcm.backend.testcase.TestCase;
import com.tcm.common.enums.TestStatus;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;

import java.util.List;

/**
 * Truy van thong ke chi doc tren bang test_cases (thuoc mang TV3) cho Dashboard/bao cao.
 * Dat o mang report de khong phai sua TestCaseRepository.
 */
public interface ReportQueries extends Repository<TestCase, Long> {

    /**
     * Tien do theo nguoi duoc giao. Moi dong: [userId, fullName, so TC duoc giao, so TC da thuc thi].
     * "Da thuc thi" = trang thai gan nhat khac notRun.
     */
    @Query("select u.id, u.fullName, count(tc), sum(case when tc.status = :notRun then 0 else 1 end)"
            + " from TestCase tc join tc.assignee u where tc.project.id = :projectId"
            + " group by u.id, u.fullName")
    List<Object[]> progressByAssignee(Long projectId, TestStatus notRun);
}
