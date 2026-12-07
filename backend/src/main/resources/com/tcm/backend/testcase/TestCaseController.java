package com.tcm.backend.testcase;

import com.tcm.backend.testcase.excel.TestCaseExcelService;
import com.tcm.common.api.ApiPaths;
import com.tcm.common.dto.TestCaseDto;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

@RestController
@RequestMapping(ApiPaths.TEST_CASES)
@RequiredArgsConstructor
public class TestCaseController {

    private final TestCaseService testCaseService;
    private final TestCaseExcelService excelService;

    @GetMapping
    public List<TestCaseDto> list(@PathVariable Long projectId) {
        return testCaseService.list(projectId);
    }

    @PostMapping
    public TestCaseDto create(@PathVariable Long projectId, @RequestBody TestCaseDto dto) {
        return testCaseService.create(projectId, dto);
    }

    @DeleteMapping("/{id}")
    public void delete(@PathVariable Long projectId, @PathVariable Long id) {
        testCaseService.delete(id);
    }

    @GetMapping("/export")
    public ResponseEntity<byte[]> export(@PathVariable Long projectId) {
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=testcases.xlsx")
                .contentType(MediaType.parseMediaType(
                        "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"))
                .body(excelService.export(testCaseService.list(projectId)));
    }

    @PostMapping(value = "/import", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public List<TestCaseDto> importExcel(@PathVariable Long projectId, @RequestParam("file") MultipartFile file) {
        return excelService.parse(file).stream().map(dto -> testCaseService.create(projectId, dto)).toList();
    }
}
