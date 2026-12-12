package com.tcm.backend.testcase;

import com.tcm.backend.shared.BusinessException;
import com.tcm.common.api.ApiError;
import com.tcm.common.api.ApiPaths;
import com.tcm.common.dto.TestCaseAssignRequest;
import com.tcm.common.dto.TestCaseDto;
import com.tcm.common.enums.Priority;
import com.tcm.common.enums.TestStatus;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.ExceptionHandler;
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
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.time.Instant;
import java.util.List;

/**
 * TV3 - REST Test Case (SRS 3.5).
 * Loc: ?keyword=&moduleId=&requirementId=&priority=&status=&assigneeId=&unassigned=true
 * (dung cho ca danh sach lan export Excel).
 */
@RestController
@RequestMapping(ApiPaths.TEST_CASES)
@RequiredArgsConstructor
public class TestCaseController {

    static final String XLSX = "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet";

    private final TestCaseService testCaseService;

    @GetMapping
    public List<TestCaseDto> list(@PathVariable Long projectId,
                                  @RequestParam(required = false) String keyword,
                                  @RequestParam(required = false) Long moduleId,
                                  @RequestParam(required = false) Long requirementId,
                                  @RequestParam(required = false) Priority priority,
                                  @RequestParam(required = false) TestStatus status,
                                  @RequestParam(required = false) Long assigneeId,
                                  @RequestParam(required = false) Boolean unassigned) {
        return testCaseService.list(projectId,
                new TestCaseFilter(keyword, moduleId, requirementId, priority, status, assigneeId, unassigned));
    }

    @GetMapping("/{id}")
    public TestCaseDto get(@PathVariable Long projectId, @PathVariable Long id) {
        return testCaseService.find(projectId, id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public TestCaseDto create(@PathVariable Long projectId, @RequestBody TestCaseDto dto) {
        return testCaseService.create(projectId, dto);
    }

    @PutMapping("/{id}")
    public TestCaseDto update(@PathVariable Long projectId, @PathVariable Long id, @RequestBody TestCaseDto dto) {
        return testCaseService.update(projectId, id, dto);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long projectId, @PathVariable Long id) {
        testCaseService.delete(projectId, id);
    }

    /** Phan cong nhieu Test Case cho 1 Tester (PM/Admin); assigneeId null = bo phan cong. */
    @PatchMapping("/assign")
    public List<TestCaseDto> assign(@PathVariable Long projectId, @RequestBody TestCaseAssignRequest request) {
        return testCaseService.assign(projectId, request);
    }

    /** Tester tu nhan cac Test Case chua ai phu trach; body = danh sach id Test Case. */
    @PatchMapping("/claim")
    public List<TestCaseDto> claim(@PathVariable Long projectId, @RequestBody List<Long> testCaseIds) {
        return testCaseService.claim(projectId, testCaseIds);
    }

    /** Tester tra lai cac Test Case minh dang phu trach; body = danh sach id Test Case. */
    @PatchMapping("/release")
    public List<TestCaseDto> release(@PathVariable Long projectId, @RequestBody List<Long> testCaseIds) {
        return testCaseService.release(projectId, testCaseIds);
    }

    @GetMapping("/export")
    public ResponseEntity<byte[]> export(@PathVariable Long projectId,
                                         @RequestParam(required = false) String keyword,
                                         @RequestParam(required = false) Long moduleId,
                                         @RequestParam(required = false) Long requirementId,
                                         @RequestParam(required = false) Priority priority,
                                         @RequestParam(required = false) TestStatus status,
                                         @RequestParam(required = false) Long assigneeId,
                                         @RequestParam(required = false) Boolean unassigned) {
        byte[] body = testCaseService.exportExcel(projectId,
                new TestCaseFilter(keyword, moduleId, requirementId, priority, status, assigneeId, unassigned));
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=testcases.xlsx")
                .contentType(MediaType.parseMediaType(XLSX))
                .body(body);
    }

    /** Import tat ca hoac khong: file co dong loi -> 400 IMPORT_INVALID_ROWS, details = loi tung dong. */
    @PostMapping(value = "/import", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public List<TestCaseDto> importExcel(@PathVariable Long projectId, @RequestParam("file") MultipartFile file) {
        try (InputStream in = file.getInputStream()) {
            return testCaseService.importExcel(projectId, in);
        } catch (IOException e) {
            throw BusinessException.badRequest("IMPORT_FAILED", "Không đọc được file Excel");
        }
    }

    /** Tra danh sach loi tung dong trong ApiError.details de desktop hien day du. */
    @ExceptionHandler(TestCaseImportException.class)
    public ResponseEntity<ApiError> handleImportErrors(TestCaseImportException ex) {
        return ResponseEntity.status(ex.getStatus())
                .body(new ApiError(Instant.now(), ex.getStatus().value(), ex.getCode(), ex.getMessage(), ex.getErrors()));
    }
}
