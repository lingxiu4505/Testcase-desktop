package com.tcm.backend.testrun;

import com.tcm.backend.project.ProjectService;
import com.tcm.backend.shared.BusinessException;
import com.tcm.backend.shared.CurrentUser;
import com.tcm.backend.testcase.TestCase;
import com.tcm.backend.testcase.TestCaseService;
import com.tcm.common.dto.TestResultDto;
import com.tcm.common.dto.TestRunDto;
import com.tcm.common.enums.TestStatus;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;

/** TV3 - Quan ly thuc thi kiem thu (SRS 3.6). */
@Service
@RequiredArgsConstructor
public class TestRunService {

    private final TestRunRepository runRepository;
    private final TestResultRepository resultRepository;
    private final ProjectService projectService;
    private final TestCaseService testCaseService;

    @Transactional
    public TestRunDto create(Long projectId, TestRunDto dto) {
        TestRun run = new TestRun();
        run.setProject(projectService.get(projectId));
        run.setName(dto.name());
        run.setDescription(dto.description());
        run.setStartDate(dto.startDate());
        run.setEndDate(dto.endDate());
        run.setCreatedBy(CurrentUser.get());
        runRepository.save(run);

        for (Long caseId : dto.testCaseIds()) {
            TestResult r = new TestResult();
            r.setTestRun(run);
            r.setTestCase(testCaseService.get(caseId));
            resultRepository.save(r);
        }
        return toDto(run, dto.testCaseIds());
    }

    @Transactional(readOnly = true)
    public List<TestResultDto> results(Long runId) {
        return resultRepository.findByTestRunId(runId).stream().map(TestRunService::toDto).toList();
    }

    /** Tester nhap ket qua thuc te + trang thai; dong bo trang thai moi nhat len Test Case. */
    @Transactional
    public TestResultDto record(Long resultId, TestStatus status, String actualResult, String note) {
        TestResult r = resultRepository.findById(resultId)
                .orElseThrow(() -> BusinessException.notFound("TestResult", resultId));
        r.setStatus(status);
        r.setActualResult(actualResult);
        r.setNote(note);
        r.setTester(CurrentUser.get());
        r.setExecutedAt(Instant.now());

        TestCase tc = r.getTestCase();
        tc.setStatus(status);
        tc.setActualResult(actualResult);
        return toDto(r);
    }

    private static TestRunDto toDto(TestRun run, List<Long> caseIds) {
        return new TestRunDto(run.getId(), run.getProject().getId(), run.getName(), run.getDescription(),
                run.getStatus(), run.getStartDate(), run.getEndDate(), caseIds);
    }

    private static TestResultDto toDto(TestResult r) {
        return new TestResultDto(r.getId(), r.getTestRun().getId(), r.getTestCase().getId(),
                r.getTester() == null ? null : r.getTester().getId(),
                r.getStatus(), r.getActualResult(), r.getNote(), r.getExecutedAt(), List.of());
    }
}
