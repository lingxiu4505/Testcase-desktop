package com.tcm.backend.bug;

import com.tcm.common.api.ApiPaths;
import com.tcm.common.dto.BugDto;
import com.tcm.common.dto.BugHistoryDto;
import com.tcm.common.enums.BugStatus;
import com.tcm.common.enums.Severity;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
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

import java.util.List;

/**
 * TV4 - REST quan ly loi (SRS 3.7). Quyen theo du an va theo vai tro kiem tra trong BugService.
 * Tai anh: POST /{bugId}/attachments (multipart "file"); xem anh: GET ApiPaths.ATTACHMENTS/{id}.
 */
@RestController
@RequestMapping(ApiPaths.BUGS)
@RequiredArgsConstructor
public class BugController {

    private final BugService bugService;

    /** ?status=&severity=&assigneeId= de loc (tuy chon). */
    @GetMapping
    public List<BugDto> list(@PathVariable Long projectId,
                             @RequestParam(required = false) BugStatus status,
                             @RequestParam(required = false) Severity severity,
                             @RequestParam(required = false) Long assigneeId) {
        return bugService.list(projectId, status, severity, assigneeId);
    }

    @GetMapping("/{bugId}")
    public BugDto get(@PathVariable Long projectId, @PathVariable Long bugId) {
        return bugService.find(projectId, bugId);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public BugDto create(@PathVariable Long projectId, @RequestBody BugDto dto) {
        return bugService.create(projectId, dto);
    }

    @PutMapping("/{bugId}")
    public BugDto update(@PathVariable Long projectId, @PathVariable Long bugId, @RequestBody BugDto dto) {
        return bugService.update(projectId, bugId, dto);
    }

    @PatchMapping("/{bugId}/assign")
    public BugDto assign(@PathVariable Long projectId, @PathVariable Long bugId, @RequestParam Long developerId) {
        return bugService.assign(projectId, bugId, developerId);
    }

    @PatchMapping("/{bugId}/status")
    public BugDto transition(@PathVariable Long projectId, @PathVariable Long bugId,
                             @RequestParam BugStatus status, @RequestParam(required = false) String comment) {
        return bugService.transition(projectId, bugId, status, comment);
    }

    @GetMapping("/{bugId}/history")
    public List<BugHistoryDto> history(@PathVariable Long projectId, @PathVariable Long bugId) {
        return bugService.history(projectId, bugId);
    }

    @PostMapping(value = "/{bugId}/attachments", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public BugDto attach(@PathVariable Long projectId, @PathVariable Long bugId,
                         @RequestParam("file") MultipartFile file) {
        return bugService.attach(projectId, bugId, file);
    }
}
