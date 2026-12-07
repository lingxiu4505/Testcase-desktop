package com.tcm.backend.bug;

import com.tcm.common.api.ApiPaths;
import com.tcm.common.dto.BugDto;
import com.tcm.common.enums.BugStatus;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping(ApiPaths.BUGS)
@RequiredArgsConstructor
public class BugController {

    private final BugService bugService;

    @GetMapping
    public List<BugDto> list(@PathVariable Long projectId) {
        return bugService.list(projectId);
    }

    @PostMapping
    public BugDto create(@PathVariable Long projectId, @RequestBody BugDto dto) {
        return bugService.create(projectId, dto);
    }

    @PatchMapping("/{bugId}/assign")
    public BugDto assign(@PathVariable Long projectId, @PathVariable Long bugId, @RequestParam Long developerId) {
        return bugService.assign(bugId, developerId);
    }

    @PatchMapping("/{bugId}/status")
    public BugDto transition(@PathVariable Long projectId, @PathVariable Long bugId,
                             @RequestParam BugStatus status, @RequestParam(required = false) String comment) {
        return bugService.transition(bugId, status, comment);
    }
}
