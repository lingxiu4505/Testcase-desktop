package com.tcm.backend.report;

import com.tcm.common.api.ApiPaths;
import com.tcm.common.dto.DashboardDto;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;

@RestController
@RequestMapping(ApiPaths.REPORTS)
@RequiredArgsConstructor
public class ReportController {

    public static final MediaType XLSX =
            MediaType.parseMediaType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");

    private final ReportService reportService;

    @GetMapping("/dashboard")
    public DashboardDto dashboard(@PathVariable Long projectId) {
        return reportService.dashboard(projectId);
    }

    /** Bao cao kiem thu dang Excel (.xlsx). */
    @GetMapping("/export")
    public ResponseEntity<byte[]> export(@PathVariable Long projectId) {
        byte[] file = reportService.exportExcel(projectId);
        String fileName = "bao-cao-kiem-thu-" + projectId + "-" + LocalDate.now() + ".xlsx";
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.attachment().filename(fileName).build().toString())
                .contentType(XLSX)
                .body(file);
    }
}
