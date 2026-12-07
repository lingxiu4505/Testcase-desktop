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
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * TV2 - Chuc nang trong tam (SRS 3.4).
 * Luong: Requirement -> Prompt -> AiProvider -> ban nhap (PENDING) -> Tester sua/duyet -> luu.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AiTestCaseService {

    static final String BAD_RESPONSE_CODE = "AI_BAD_RESPONSE";

    private final AiProvider aiProvider;
    private final PromptBuilder promptBuilder;
    private final AiResponseParser responseParser;
    private final AiGenerationJobRepository jobRepository;
    private final RequirementService requirementService;
    private final TestCaseService testCaseService;

    public AiGenerationResultDto generate(Long projectId, AiGenerateRequest request) {
        if (request == null || request.requirementId() == null) {
            throw BusinessException.badRequest("NO_REQUIREMENT", "Chon yeu cau can sinh Test Case");
        }
        if (request.techniques() == null || request.techniques().isEmpty()) {
            throw BusinessException.badRequest("NO_TECHNIQUE", "Chon it nhat mot ky thuat kiem thu");
        }
        Requirement req = requirementService.get(projectId, request.requirementId());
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
            List<TestCaseDto> drafts = callAndParse(job, prompt, req);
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
        if (approvedDrafts == null || approvedDrafts.isEmpty()) {
            throw BusinessException.badRequest("NO_DRAFT", "Chon it nhat mot Test Case de duyet");
        }
        return testCaseService.saveApprovedAiDrafts(projectId, approvedDrafts);
    }

    /**
     * Goi AI va chuyen ket qua thanh ban nhap. Neu AI tra JSON hong thi nhac lai va thu them
     * DUNG 1 lan; loi mang / loi API khong thu lai (bao ngay cho nguoi dung - NFR07).
     */
    private List<TestCaseDto> callAndParse(AiGenerationJob job, String prompt, Requirement req) {
        String raw = aiProvider.complete(prompt);
        job.setRawResponse(raw);
        try {
            return responseParser.parse(raw, req.getId(), req.getCode());
        } catch (AiException first) {
            if (!BAD_RESPONSE_CODE.equals(first.getCode())) {
                throw first;
            }
            log.warn("AI ({}) tra ve ket qua khong hop le cho yeu cau {}: {} -> thu lai 1 lan",
                    aiProvider.name(), req.getCode(), first.getMessage());
            String retryRaw = aiProvider.complete(promptBuilder.buildRetry(prompt));
            job.setRawResponse("--- LAN 1 ---\n" + raw + "\n--- LAN 2 (thu lai) ---\n" + retryRaw);
            return responseParser.parse(retryRaw, req.getId(), req.getCode());
        }
    }
}
