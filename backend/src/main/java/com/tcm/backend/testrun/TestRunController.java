package com.tcm.backend.testrun;

import com.tcm.common.api.ApiPaths;
import com.tcm.common.dto.TestResultDto;
import com.tcm.common.dto.TestRunDto;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping(ApiPaths.TEST_RUNS)
@RequiredArgsConstructor
public class TestRunController {

    private final TestRunService testRunService;

    @PostMapping
    public TestRunDto create(@PathVariable Long projectId, @RequestBody TestRunDto dto) {
        return testRunService.create(projectId, dto);
    }

    @GetMapping("/{runId}/results")
    public List<TestResultDto> results(@PathVariable Long projectId, @PathVariable Long runId) {
        return testRunService.results(runId);
    }

    @PutMapping("/results/{resultId}")
    public TestResultDto record(@PathVariable Long projectId, @PathVariable Long resultId,
                                @RequestBody TestResultDto body) {
        return testRunService.record(resultId, body.status(), body.actualResult(), body.note());
    }
}
