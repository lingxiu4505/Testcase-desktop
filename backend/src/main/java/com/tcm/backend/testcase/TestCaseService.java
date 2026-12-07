package com.tcm.backend.testcase;

import com.tcm.backend.project.Project;
import com.tcm.backend.project.ProjectService;
import com.tcm.backend.requirement.RequirementService;
import com.tcm.backend.shared.BusinessException;
import com.tcm.backend.shared.CurrentUser;
import com.tcm.common.dto.TestCaseDto;
import com.tcm.common.enums.Priority;
import com.tcm.common.enums.ReviewStatus;
import com.tcm.common.enums.TestCaseOrigin;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/** TV3 - Quan ly Test Case (SRS 3.5). */
@Service
@RequiredArgsConstructor
public class TestCaseService {

    private final TestCaseRepository testCaseRepository;
    private final ProjectService projectService;
    private final RequirementService requirementService;

    @Transactional(readOnly = true)
    public List<TestCaseDto> list(Long projectId) {
        // TODO(TV3): tim kiem/loc theo module, priority, status, assignee (JpaSpecificationExecutor)
        return testCaseRepository.findByProjectId(projectId).stream().map(TestCaseMapper::toDto).toList();
    }

    @Transactional
    public TestCaseDto create(Long projectId, TestCaseDto dto) {
        TestCase tc = newEntity(projectService.get(projectId), dto);
        tc.setOrigin(TestCaseOrigin.MANUAL);
        return TestCaseMapper.toDto(testCaseRepository.save(tc));
    }

    @Transactional
    public List<TestCaseDto> saveApprovedAiDrafts(Long projectId, List<TestCaseDto> drafts) {
        Project project = projectService.get(projectId);
        return drafts.stream().map(d -> {
            TestCase tc = newEntity(project, d);
            tc.setOrigin(TestCaseOrigin.AI_GENERATED);
            tc.setReviewStatus(ReviewStatus.APPROVED);
            tc.setTechnique(d.technique());
            tc.setType(d.type());
            return TestCaseMapper.toDto(testCaseRepository.save(tc));
        }).toList();
    }

    @Transactional
    public void delete(Long id) {
        testCaseRepository.deleteById(id);
    }

    public TestCase get(Long id) {
        return testCaseRepository.findById(id).orElseThrow(() -> BusinessException.notFound("TestCase", id));
    }

    private TestCase newEntity(Project project, TestCaseDto dto) {
        TestCase tc = new TestCase();
        tc.setProject(project);
        tc.setCode(dto.code() != null ? dto.code() : nextCode(project));
        tc.setName(dto.name());
        tc.setPrecondition(dto.precondition());
        tc.setSteps(dto.steps());
        tc.setTestData(dto.testData());
        tc.setExpectedResult(dto.expectedResult());
        tc.setPriority(dto.priority() == null ? Priority.MEDIUM : dto.priority());
        if (dto.requirementId() != null) {
            tc.setRequirement(requirementService.get(dto.requirementId()));
        }
        tc.setCreatedBy(CurrentUser.get());
        return tc;
    }

    private String nextCode(Project project) {
        // TODO(TV3): thay bang bo dem an toan khi nhieu nguoi tao dong thoi
        return "TC-%04d".formatted(testCaseRepository.nextSequence(project.getId()) + 1);
    }
}
