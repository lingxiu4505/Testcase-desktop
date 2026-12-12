package com.tcm.backend.requirement;

import com.tcm.backend.project.ProductModule;
import com.tcm.backend.project.ProductModuleRepository;
import com.tcm.backend.project.Project;
import com.tcm.backend.project.ProjectService;
import com.tcm.backend.requirement.parser.DocumentParserRegistry;
import com.tcm.backend.requirement.parser.ParsedDocument;
import com.tcm.backend.shared.BusinessException;
import com.tcm.backend.shared.CurrentUser;
import com.tcm.backend.testcase.TestCaseRepository;
import com.tcm.common.dto.RequirementDto;
import com.tcm.common.dto.RequirementImportRequest;
import com.tcm.common.enums.RequirementSource;
import com.tcm.common.enums.Role;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** TV2 - Quan ly yeu cau phan mem (SRS 3.3). */
@Service
@RequiredArgsConstructor
public class RequirementService {

    static final int MAX_CODE_LENGTH = 30;
    static final int MAX_TITLE_LENGTH = 255;
    static final int MAX_SOURCE_FILE_LENGTH = 255;
    /** Gioi han so yeu cau trong 1 lan import de tranh request qua lon. */
    static final int MAX_IMPORT_ITEMS = 500;

    private final RequirementRepository requirementRepository;
    private final TestCaseRepository testCaseRepository;
    private final ProjectService projectService;
    private final ProductModuleRepository moduleRepository;
    private final DocumentParserRegistry parserRegistry;

    /** Danh sach yeu cau cua du an; moduleId != null thi chi lay yeu cau thuoc module do. */
    @Transactional(readOnly = true)
    public List<RequirementDto> list(Long projectId, Long moduleId) {
        List<Requirement> items = moduleId == null
                ? requirementRepository.findByProjectIdOrderByCodeAsc(projectId)
                : requirementRepository.findByProjectIdAndModuleIdOrderByCodeAsc(projectId, moduleId);
        return items.stream().map(this::toDto).toList();
    }

    @Transactional(readOnly = true)
    public RequirementDto find(Long projectId, Long id) {
        return toDto(get(projectId, id));
    }

    @Transactional
    public RequirementDto create(Long projectId, RequirementDto dto) {
        requireEditor();
        Project project = projectService.get(projectId);
        String code = normalizeCode(dto.code());
        if (code == null) {
            code = nextCode(projectId, Set.of());
        } else {
            ensureCodeAvailable(projectId, code, Set.of());
        }
        Requirement r = newRequirement(project, dto, code, RequirementSource.MANUAL, null);
        return toDto(requirementRepository.save(r));
    }

    @Transactional
    public RequirementDto update(Long projectId, Long id, RequirementDto dto) {
        requireEditor();
        Requirement r = get(projectId, id);
        String code = normalizeCode(dto.code());
        if (code != null && !code.equals(r.getCode())) {
            ensureCodeAvailable(projectId, code, Set.of());
            r.setCode(code);
        }
        r.setTitle(requireTitle(dto.title()));
        r.setContent(requireContent(dto.content()));
        r.setModule(resolveModule(projectId, dto.moduleId()));
        return toDto(r);
    }

    /**
     * Import Word/PDF/TXT: tra ve noi dung da trich xuat de nguoi dung xem lai
     * va tach thanh tung yeu cau truoc khi luu.
     */
    public ParsedDocument extract(MultipartFile file) {
        requireEditor();
        try (InputStream in = file.getInputStream()) {
            return parserRegistry.parse(file.getOriginalFilename(), in);
        } catch (IOException e) {
            throw BusinessException.badRequest("IMPORT_FAILED", "Không đọc được tệp: " + e.getMessage());
        }
    }

    /** Luu cac yeu cau da tach tu tai lieu import (tat ca hoac khong yeu cau nao). */
    @Transactional
    public List<RequirementDto> importAll(Long projectId, RequirementImportRequest request) {
        requireEditor();
        if (request == null || request.requirements() == null || request.requirements().isEmpty()) {
            throw BusinessException.badRequest("IMPORT_EMPTY", "Không có yêu cầu nào để lưu");
        }
        if (request.requirements().size() > MAX_IMPORT_ITEMS) {
            throw BusinessException.badRequest("IMPORT_TOO_LARGE",
                    "Mỗi lần import tối đa " + MAX_IMPORT_ITEMS + " yêu cầu");
        }
        RequirementSource source = request.source() == null ? RequirementSource.MANUAL : request.source();
        String sourceFile = truncate(blankToNull(request.sourceFile()), MAX_SOURCE_FILE_LENGTH);

        Project project = projectService.get(projectId);
        // Luot 1: giu cho cac ma nguoi dung tu nhap, de ma tu sinh o luot 2 khong trung voi chung
        Set<String> usedInBatch = new HashSet<>();
        for (RequirementDto dto : request.requirements()) {
            String code = dto == null ? null : normalizeCode(dto.code());
            if (code != null) {
                ensureCodeAvailable(projectId, code, usedInBatch);
                usedInBatch.add(code);
            }
        }
        // Luot 2: tao entity, sinh ma cho yeu cau de trong ma
        List<Requirement> created = new ArrayList<>();
        for (RequirementDto dto : request.requirements()) {
            String code = dto == null ? null : normalizeCode(dto.code());
            if (code == null) {
                code = nextCode(projectId, usedInBatch);
                usedInBatch.add(code);
            }
            created.add(newRequirement(project, dto, code, source, sourceFile));
        }
        return requirementRepository.saveAll(created).stream().map(this::toDto).toList();
    }

    @Transactional
    public void delete(Long projectId, Long id) {
        requireEditor();
        requirementRepository.delete(get(projectId, id));
    }

    /**
     * Them/sua/xoa/import yeu cau: PM, Admin, Tester. Developer chi xem - tai lieu yeu cau
     * la co so de Tester thiet ke va thuc thi kiem thu.
     */
    private static void requireEditor() {
        if (CurrentUser.get().getRole() == Role.DEVELOPER) {
            throw new BusinessException(HttpStatus.FORBIDDEN, "REQUIREMENT_READ_ONLY",
                    "Developer chỉ được xem yêu cầu, không được thêm, sửa, xóa hoặc import");
        }
    }

    /** Dung cho mang khac (Test Case, AI) khi chi co id. */
    public Requirement get(Long id) {
        return requirementRepository.findById(id).orElseThrow(() -> BusinessException.notFound("Requirement", id));
    }

    /** Lay yeu cau va dam bao no thuoc dung du an tren URL. */
    public Requirement get(Long projectId, Long id) {
        return requirementRepository.findByIdAndProjectId(id, projectId)
                .orElseThrow(() -> BusinessException.notFound("Requirement", id));
    }

    /** code da duoc kiem tra/sinh truoc khi goi. */
    private Requirement newRequirement(Project project, RequirementDto dto, String code,
                                       RequirementSource source, String sourceFile) {
        if (dto == null) {
            throw BusinessException.badRequest("VALIDATION_ERROR", "Thiếu dữ liệu yêu cầu");
        }
        Long projectId = project.getId();
        Requirement r = new Requirement();
        r.setProject(project);
        r.setCode(code);
        r.setTitle(requireTitle(dto.title()));
        r.setContent(requireContent(dto.content()));
        r.setModule(resolveModule(projectId, dto.moduleId()));
        r.setSource(source);
        r.setSourceFile(sourceFile);
        r.setCreatedBy(CurrentUser.get());
        return r;
    }

    /** Module phai ton tai va thuoc cung du an voi yeu cau. */
    private ProductModule resolveModule(Long projectId, Long moduleId) {
        if (moduleId == null) {
            return null;
        }
        ProductModule module = moduleRepository.findById(moduleId)
                .orElseThrow(() -> BusinessException.notFound("Module", moduleId));
        if (!module.getProject().getId().equals(projectId)) {
            throw BusinessException.badRequest("MODULE_NOT_IN_PROJECT", "Module không thuộc dự án này");
        }
        return module;
    }

    private void ensureCodeAvailable(Long projectId, String code, Set<String> usedInBatch) {
        if (code.length() > MAX_CODE_LENGTH) {
            throw BusinessException.badRequest("VALIDATION_ERROR",
                    "Mã yêu cầu tối đa " + MAX_CODE_LENGTH + " ký tự");
        }
        if (usedInBatch.contains(code) || requirementRepository.existsByProjectIdAndCode(projectId, code)) {
            throw new BusinessException(HttpStatus.CONFLICT, "DUPLICATE_CODE", "Mã yêu cầu '" + code + "' đã tồn tại");
        }
    }

    /** Sinh ma REQ-001, REQ-002... bo qua ma da dung trong du an hoac trong lo dang import. */
    private String nextCode(Long projectId, Set<String> usedInBatch) {
        long n = requirementRepository.countByProjectId(projectId) + 1;
        String code;
        do {
            code = "REQ-%03d".formatted(n++);
        } while (usedInBatch.contains(code) || requirementRepository.existsByProjectIdAndCode(projectId, code));
        return code;
    }

    private static String normalizeCode(String code) {
        return blankToNull(code) == null ? null : code.strip();
    }

    private static String requireTitle(String title) {
        if (blankToNull(title) == null) {
            throw BusinessException.badRequest("VALIDATION_ERROR", "Tiêu đề yêu cầu không được để trống");
        }
        String t = title.strip();
        if (t.length() > MAX_TITLE_LENGTH) {
            throw BusinessException.badRequest("VALIDATION_ERROR",
                    "Tiêu đề yêu cầu tối đa " + MAX_TITLE_LENGTH + " ký tự");
        }
        return t;
    }

    private static String requireContent(String content) {
        if (blankToNull(content) == null) {
            throw BusinessException.badRequest("VALIDATION_ERROR", "Nội dung yêu cầu không được để trống");
        }
        return content.strip();
    }

    private static String blankToNull(String s) {
        return s == null || s.isBlank() ? null : s;
    }

    private static String truncate(String s, int max) {
        return s == null || s.length() <= max ? s : s.substring(0, max);
    }

    private RequirementDto toDto(Requirement r) {
        return new RequirementDto(r.getId(), r.getProject().getId(),
                r.getModule() == null ? null : r.getModule().getId(),
                r.getCode(), r.getTitle(), r.getContent(), r.getSource(),
                r.getId() == null ? 0 : (int) testCaseRepository.countByRequirementId(r.getId()));
    }
}
