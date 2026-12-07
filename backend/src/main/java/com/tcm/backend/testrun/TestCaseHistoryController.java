package com.tcm.backend.testrun;

import com.tcm.common.api.ApiPaths;
import com.tcm.common.dto.TestResultDto;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** TV3 - Lich su thuc thi cua 1 Test Case qua cac dot kiem thu (SRS 3.6 - luu lich su kiem thu). */
@RestController
@RequestMapping(ApiPaths.TEST_CASES)
@RequiredArgsConstructor
public class TestCaseHistoryController {

    private final TestRunService testRunService;

    @GetMapping("/{testCaseId}/history")
    public List<TestResultDto> history(@PathVariable Long projectId, @PathVariable Long testCaseId) {
        return testRunService.history(projectId, testCaseId);
    }
}
