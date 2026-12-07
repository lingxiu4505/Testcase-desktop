package com.tcm.backend.requirement;

import com.tcm.backend.requirement.parser.ParsedDocument;
import com.tcm.common.api.ApiPaths;
import com.tcm.common.dto.RequirementDto;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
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
@RequestMapping(ApiPaths.REQUIREMENTS)
@RequiredArgsConstructor
public class RequirementController {

    private final RequirementService requirementService;

    @GetMapping
    public List<RequirementDto> list(@PathVariable Long projectId) {
        return requirementService.list(projectId);
    }

    @PostMapping
    public RequirementDto create(@PathVariable Long projectId, @RequestBody RequirementDto dto) {
        return requirementService.create(projectId, dto);
    }

    @PostMapping(value = "/extract", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ParsedDocument extract(@PathVariable Long projectId, @RequestParam("file") MultipartFile file) {
        return requirementService.extract(file);
    }

    @DeleteMapping("/{id}")
    public void delete(@PathVariable Long projectId, @PathVariable Long id) {
        requirementService.delete(id);
    }
}
