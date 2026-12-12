package com.tcm.backend.requirement;

import com.tcm.backend.project.ProductModule;
import com.tcm.backend.project.ProductModuleRepository;
import com.tcm.backend.project.Project;
import com.tcm.backend.project.ProjectService;
import com.tcm.backend.requirement.parser.DocumentParserRegistry;
import com.tcm.backend.shared.BusinessException;
import com.tcm.backend.testcase.TestCaseRepository;
import com.tcm.backend.user.User;
import com.tcm.common.dto.RequirementDto;
import com.tcm.common.dto.RequirementImportRequest;
import com.tcm.common.enums.RequirementSource;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class RequirementServiceTest {

    private final RequirementRepository repo = mock(RequirementRepository.class);
    private final TestCaseRepository testCaseRepo = mock(TestCaseRepository.class);
    private final ProjectService projectService = mock(ProjectService.class);
    private final ProductModuleRepository moduleRepo = mock(ProductModuleRepository.class);

    private RequirementService service;
    private Project project;

    @BeforeEach
    void setUp() {
        service = new RequirementService(repo, testCaseRepo, projectService, moduleRepo,
                new DocumentParserRegistry(List.of()));
        project = withId(new Project(), 1L);
        when(projectService.get(1L)).thenReturn(project);
        when(repo.save(any())).thenAnswer(inv -> inv.getArgument(0));
        when(repo.saveAll(anyList())).thenAnswer(inv -> inv.getArgument(0));
        SecurityContextHolder.getContext()
                .setAuthentication(new UsernamePasswordAuthenticationToken(new User(), null, List.of()));
    }

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void createAssignsModuleOfSameProject() {
        ProductModule module = module(7L, project);
        when(moduleRepo.findById(7L)).thenReturn(Optional.of(module));

        RequirementDto saved = service.create(1L, dto(7L, "REQ-01", "Đăng nhập", "Noi dung"));

        assertThat(saved.moduleId()).isEqualTo(7L);
        assertThat(saved.code()).isEqualTo("REQ-01");
        assertThat(saved.source()).isEqualTo(RequirementSource.MANUAL);
    }

    @Test
    void createRejectsModuleOfAnotherProject() {
        when(moduleRepo.findById(9L)).thenReturn(Optional.of(module(9L, withId(new Project(), 2L))));

        assertThatThrownBy(() -> service.create(1L, dto(9L, "REQ-01", "T", "C")))
                .isInstanceOf(BusinessException.class)
                .extracting("code").isEqualTo("MODULE_NOT_IN_PROJECT");
        verify(repo, never()).save(any());
    }

    @Test
    void createGeneratesCodeWhenBlank() {
        when(repo.countByProjectId(1L)).thenReturn(2L);
        when(repo.existsByProjectIdAndCode(1L, "REQ-003")).thenReturn(true);

        RequirementDto saved = service.create(1L, dto(null, "  ", "T", "C"));

        assertThat(saved.code()).isEqualTo("REQ-004");
    }

    @Test
    void createRejectsDuplicateCode() {
        when(repo.existsByProjectIdAndCode(1L, "REQ-01")).thenReturn(true);

        assertThatThrownBy(() -> service.create(1L, dto(null, "REQ-01", "T", "C")))
                .isInstanceOf(BusinessException.class)
                .satisfies(e -> assertThat(((BusinessException) e).getStatus()).isEqualTo(HttpStatus.CONFLICT));
    }

    @Test
    void createValidatesTitleAndContent() {
        assertThatThrownBy(() -> service.create(1L, dto(null, "R1", " ", "C")))
                .hasMessageContaining("Tiêu đề");
        assertThatThrownBy(() -> service.create(1L, dto(null, "R1", "T", null)))
                .hasMessageContaining("Nội dung");
    }

    @Test
    void updateChangesFieldsAndClearsModule() {
        Requirement existing = requirement(3L, "REQ-01");
        existing.setModule(module(7L, project));
        when(repo.findByIdAndProjectId(3L, 1L)).thenReturn(Optional.of(existing));

        RequirementDto updated = service.update(1L, 3L, dto(null, "REQ-01", " Tieu de moi ", "Noi dung moi"));

        assertThat(updated.title()).isEqualTo("Tieu de moi");
        assertThat(updated.content()).isEqualTo("Noi dung moi");
        assertThat(updated.moduleId()).isNull();
        verify(repo, never()).existsByProjectIdAndCode(anyLong(), anyString());
    }

    @Test
    void updateRejectsCodeUsedByAnotherRequirement() {
        when(repo.findByIdAndProjectId(3L, 1L)).thenReturn(Optional.of(requirement(3L, "REQ-01")));
        when(repo.existsByProjectIdAndCode(1L, "REQ-02")).thenReturn(true);

        assertThatThrownBy(() -> service.update(1L, 3L, dto(null, "REQ-02", "T", "C")))
                .isInstanceOf(BusinessException.class)
                .extracting("code").isEqualTo("DUPLICATE_CODE");
    }

    @Test
    void requirementOfAnotherProjectIsNotFound() {
        when(repo.findByIdAndProjectId(3L, 1L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.delete(1L, 3L)).isInstanceOf(BusinessException.class)
                .extracting("code").isEqualTo("NOT_FOUND");
        verify(repo, never()).delete(any());
    }

    @Test
    void listFiltersByModuleWhenGiven() {
        Requirement r = requirement(3L, "REQ-01");
        when(repo.findByProjectIdAndModuleIdOrderByCodeAsc(1L, 7L)).thenReturn(List.of(r));
        when(testCaseRepo.countByRequirementId(3L)).thenReturn(4L);

        List<RequirementDto> list = service.list(1L, 7L);

        assertThat(list).singleElement().satisfies(d -> assertThat(d.linkedTestCaseCount()).isEqualTo(4));
        verify(repo, never()).findByProjectIdOrderByCodeAsc(any());
    }

    @Test
    void importSavesAllWithSourceAndUniqueGeneratedCodes() {
        when(repo.countByProjectId(1L)).thenReturn(0L);
        RequirementImportRequest req = new RequirementImportRequest(RequirementSource.PDF, "srs.pdf", List.of(
                dto(null, null, "Đăng nhập", "Noi dung 1"),
                dto(null, "REQ-001", "Đăng xuất", "Noi dung 2"),
                dto(null, "", "Tim kiem", "Noi dung 3")));

        List<RequirementDto> saved = service.importAll(1L, req);

        assertThat(saved).extracting(RequirementDto::code).doesNotHaveDuplicates().hasSize(3);
        assertThat(saved).extracting(RequirementDto::source).containsOnly(RequirementSource.PDF);
        assertThat(saved).extracting(RequirementDto::title).containsExactly("Đăng nhập", "Đăng xuất", "Tim kiem");
    }

    @Test
    void importStoresSourceFileOnEachRequirement() {
        RequirementImportRequest req = new RequirementImportRequest(RequirementSource.WORD, "yeu-cau.docx",
                List.of(dto(null, "A", "T", "C")));
        List<Requirement> captured = new java.util.ArrayList<>();
        when(repo.saveAll(anyList())).thenAnswer(inv -> {
            captured.addAll(inv.getArgument(0));
            return inv.getArgument(0);
        });

        service.importAll(1L, req);

        assertThat(captured).singleElement().satisfies(r -> {
            assertThat(r.getSourceFile()).isEqualTo("yeu-cau.docx");
            assertThat(r.getSource()).isEqualTo(RequirementSource.WORD);
        });
    }

    @Test
    void importRejectsDuplicateCodesInsideBatch() {
        RequirementImportRequest req = new RequirementImportRequest(RequirementSource.TXT, "a.txt", List.of(
                dto(null, "X", "T1", "C1"), dto(null, "X", "T2", "C2")));

        assertThatThrownBy(() -> service.importAll(1L, req))
                .isInstanceOf(BusinessException.class)
                .extracting("code").isEqualTo("DUPLICATE_CODE");
        verify(repo, never()).saveAll(anyList());
    }

    @Test
    void importRejectsEmptyList() {
        assertThatThrownBy(() -> service.importAll(1L, new RequirementImportRequest(RequirementSource.TXT, "a", List.of())))
                .isInstanceOf(BusinessException.class)
                .extracting("code").isEqualTo("IMPORT_EMPTY");
    }

    private Requirement requirement(Long id, String code) {
        Requirement r = withId(new Requirement(), id);
        r.setProject(project);
        r.setCode(code);
        r.setTitle("T");
        r.setContent("C");
        return r;
    }

    private static ProductModule module(Long id, Project p) {
        ProductModule m = withId(new ProductModule(), id);
        m.setProject(p);
        return m;
    }

    private static RequirementDto dto(Long moduleId, String code, String title, String content) {
        return new RequirementDto(null, null, moduleId, code, title, content, null, 0);
    }

    private static <T> T withId(T entity, Long id) {
        ReflectionTestUtils.setField(entity, "id", id);
        return entity;
    }
}
