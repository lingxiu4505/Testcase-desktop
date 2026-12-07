package com.tcm.backend.requirement;

import com.tcm.backend.project.ProjectService;
import com.tcm.backend.requirement.parser.DocumentParserRegistry;
import com.tcm.backend.requirement.parser.ParsedDocument;
import com.tcm.backend.shared.BusinessException;
import com.tcm.backend.shared.CurrentUser;
import com.tcm.backend.testcase.TestCaseRepository;
import com.tcm.common.dto.RequirementDto;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.util.List;

/** TV2 - Quan ly yeu cau phan mem (SRS 3.3). */
@Service
@RequiredArgsConstructor
public class RequirementService {

    private final RequirementRepository requirementRepository;
    private final TestCaseRepository testCaseRepository;
    private final ProjectService projectService;
    private final DocumentParserRegistry parserRegistry;

    @Transactional(readOnly = true)
    public List<RequirementDto> list(Long projectId) {
        return requirementRepository.findByProjectId(projectId).stream().map(this::toDto).toList();
    }

    @Transactional
    public RequirementDto create(Long projectId, RequirementDto dto) {
        Requirement r = new Requirement();
        r.setProject(projectService.get(projectId));
        r.setCode(dto.code());
        r.setTitle(dto.title());
        r.setContent(dto.content());
        r.setCreatedBy(CurrentUser.get());
        // TODO(TV2): gan module (dto.moduleId())
        return toDto(requirementRepository.save(r));
    }

    /**
     * Import Word/PDF/TXT: tra ve noi dung da trich xuat de nguoi dung xem lai
     * va tach thanh tung yeu cau truoc khi luu.
     */
    public ParsedDocument extract(MultipartFile file) {
        try (InputStream in = file.getInputStream()) {
            return parserRegistry.parse(file.getOriginalFilename(), in);
        } catch (IOException e) {
            throw BusinessException.badRequest("IMPORT_FAILED", "Khong doc duoc tep: " + e.getMessage());
        }
    }

    @Transactional
    public void delete(Long id) {
        requirementRepository.deleteById(id);
    }

    public Requirement get(Long id) {
        return requirementRepository.findById(id).orElseThrow(() -> BusinessException.notFound("Requirement", id));
    }

    private RequirementDto toDto(Requirement r) {
        return new RequirementDto(r.getId(), r.getProject().getId(),
                r.getModule() == null ? null : r.getModule().getId(),
                r.getCode(), r.getTitle(), r.getContent(), r.getSource(),
                (int) testCaseRepository.countByRequirementId(r.getId()));
    }
}
