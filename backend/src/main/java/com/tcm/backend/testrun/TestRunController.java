package com.tcm.backend.testrun;

import com.tcm.common.api.ApiPaths;
import com.tcm.common.dto.TestResultDto;
import com.tcm.common.dto.TestRunDto;
import com.tcm.common.enums.TestRunStatus;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** TV3 - REST thuc thi kiem thu (SRS 3.6). */
@RestController
@RequestMapping(ApiPaths.TEST_RUNS)
@RequiredArgsConstructor
public class TestRunController {

    private final TestRunService testRunService;

    @GetMapping
    public List<TestRunDto> list(@PathVariable Long projectId) {
        return testRunService.list(projectId);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public TestRunDto create(@PathVariable Long projectId, @RequestBody TestRunDto dto) {
        return testRunService.create(projectId, dto);
    }

    @GetMapping("/{runId}")
    public TestRunDto get(@PathVariable Long projectId, @PathVariable Long runId) {
        return testRunService.find(projectId, runId);
    }

    /** ?value=IN_PROGRESS | COMPLETED (chi di tien tung buoc). */
    @PatchMapping("/{runId}/status")
    public TestRunDto changeStatus(@PathVariable Long projectId, @PathVariable Long runId,
                                   @RequestParam TestRunStatus value) {
        return testRunService.changeStatus(projectId, runId, value);
    }

    @DeleteMapping("/{runId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long projectId, @PathVariable Long runId) {
        testRunService.delete(projectId, runId);
    }

    @GetMapping("/{runId}/results")
    public List<TestResultDto> results(@PathVariable Long projectId, @PathVariable Long runId) {
        return testRunService.results(projectId, runId);
    }

    /** Nhap ket qua; neu ket qua da nhap truoc do thi tao lan thuc thi moi va tra ve dong moi (id moi). */
    @PutMapping("/results/{resultId}")
    public TestResultDto record(@PathVariable Long projectId, @PathVariable Long resultId,
                                @RequestBody TestResultDto body) {
        return testRunService.record(projectId, resultId, body.status(), body.actualResult(), body.note());
    }
}
