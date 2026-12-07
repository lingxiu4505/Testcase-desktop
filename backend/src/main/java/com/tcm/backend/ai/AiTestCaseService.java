package com.tcm.backend.ai;

import com.tcm.backend.requirement.Requirement;
import com.tcm.backend.requirement.RequirementService;
import com.tcm.backend.shared.BusinessException;
import com.tcm.backend.shared.CurrentUser;
import com.tcm.backend.testcase.TestCaseService;
import com.tcm.common.dto.AiGenerateRequest;
import com.tcm.common.dto.AiGenerationResultDto;
import com.tcm.common.dto.TestCaseDto;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * TV2 - Chuc nang trong tam (SRS 3.4).
 * Luong: Requirement -> Prompt -> AiProvider -> ban nhap (PENDING) -> Tester sua/duyet -> luu.
 */
@Service
@RequiredArgsConstructor
public class AiTestCaseService {

    private final AiProvider aiProvider;
    private final PromptBuilder promptBuilder;
    private final AiResponseParser responseParser;
    private final AiGenerationJobRepository jobRepository;
    private final RequirementService requirementService;
    private final TestCaseService testCaseService;

    public AiGenerationResultDto generate(Long projectId, AiGenerateRequest request) {
        if (request.techniques() == null || request.techniques().isEmpty()) {
            throw BusinessException.badRequest("NO_TECHNIQUE", "Chon it nhat mot ky thuat kiem thu");
        }
        Requirement req = requirementService.get(request.requirementId());
        String prompt = promptBuilder.build(req, request);

        AiGenerationJob job = new AiGenerationJob();
        job.setProject(req.getProject());
        job.setRequirement(req);
        job.setProvider(aiProvider.name());
        job.setModel(aiProvider.model());
        job.setTechniques(request.techniques().toString());
        job.setPrompt(prompt);
        job.setCreatedBy(CurrentUser.get());

        try {
            String raw = aiProvider.complete(prompt);
            job.setRawResponse(raw);
            List<TestCaseDto> drafts = responseParser.parse(raw, req.getId(), req.getCode());
            job.setStatus("SUCCESS");
            jobRepository.save(job);
            return new AiGenerationResultDto(job.getId(), job.getProvider(), job.getModel(), drafts);
        } catch (AiException e) {
            job.setStatus("FAILED");
            job.setErrorMessage(e.getMessage());
            jobRepository.save(job);
            throw e;
        }
    }

    /** NFR08: chi nhung Test Case Tester da duyet moi duoc luu vao du an. */
    public List<TestCaseDto> approve(Long projectId, List<TestCaseDto> approvedDrafts) {
        return testCaseService.saveApprovedAiDrafts(projectId, approvedDrafts);
    }
}
