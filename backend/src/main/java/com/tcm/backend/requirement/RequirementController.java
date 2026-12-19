package com.tcm.backend.requirement;

import com.tcm.backend.requirement.parser.ParsedDocument;
import com.tcm.common.api.ApiPaths;
import com.tcm.common.dto.RequirementDto;
import com.tcm.common.dto.RequirementImportRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

/**
 * Moi API deu kiem tra nguoi dung la thanh vien du an (hoac Admin) - xem ProjectAccess.
 * Phan quyen ghi (annotation tren method thay the annotation cua lop):
 * import/them/sua: Admin, PM, Tester; xoa: Admin, PM; Developer chi xem.
 */
@PreAuthorize("@projectAccess.canView(#projectId)")
@RestController
@RequestMapping(ApiPaths.REQUIREMENTS)
@RequiredArgsConstructor
public class RequirementController {

    private final RequirementService requirementService;

    /** ?moduleId=... de loc theo module (SRS 3.3 - phan loai theo module). */
    @GetMapping
    public List<RequirementDto> list(@PathVariable Long projectId,
                                     @RequestParam(required = false) Long moduleId) {
        return requirementService.list(projectId, moduleId);
    }

    @GetMapping("/{id}")
    public RequirementDto get(@PathVariable Long projectId, @PathVariable Long id) {
        return requirementService.find(projectId, id);
    }

    @PreAuthorize("@projectAccess.canEditRequirements(#projectId)")
    @PostMapping
    public RequirementDto create(@PathVariable Long projectId, @RequestBody RequirementDto dto) {
        return requirementService.create(projectId, dto);
    }

    @PreAuthorize("@projectAccess.canEditRequirements(#projectId)")
    @PutMapping("/{id}")
    public RequirementDto update(@PathVariable Long projectId, @PathVariable Long id,
                                 @RequestBody RequirementDto dto) {
        return requirementService.update(projectId, id, dto);
    }

    /** Buoc 1 cua import: trich xuat text tu .docx/.pdf/.txt de nguoi dung xem truoc. */
    @PreAuthorize("@projectAccess.canEditRequirements(#projectId)")
    @PostMapping(value = "/extract", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ParsedDocument extract(@PathVariable Long projectId, @RequestParam("file") MultipartFile file) {
        return requirementService.extract(file);
    }

    /** Buoc 2 cua import: luu danh sach yeu cau da tach tu tai lieu. */
    @PreAuthorize("@projectAccess.canEditRequirements(#projectId)")
    @PostMapping("/import")
    public List<RequirementDto> importAll(@PathVariable Long projectId,
                                          @RequestBody RequirementImportRequest request) {
        return requirementService.importAll(projectId, request);
    }

    @PreAuthorize("@projectAccess.canDeleteRequirements(#projectId)")
    @DeleteMapping("/{id}")
    public void delete(@PathVariable Long projectId, @PathVariable Long id) {
        requirementService.delete(projectId, id);
    }
}
