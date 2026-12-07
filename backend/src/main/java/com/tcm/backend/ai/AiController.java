package com.tcm.backend.ai;

import com.tcm.common.api.ApiPaths;
import com.tcm.common.dto.AiGenerateRequest;
import com.tcm.common.dto.AiGenerationResultDto;
import com.tcm.common.dto.TestCaseDto;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** Moi API deu kiem tra nguoi dung la thanh vien du an (hoac Admin) - xem ProjectAccess. */
@PreAuthorize("@projectAccess.canView(#projectId)")
@RestController
@RequestMapping(ApiPaths.AI_GENERATION)
@RequiredArgsConstructor
public class AiController {

    private final AiTestCaseService aiTestCaseService;

    /** Sinh (hoac sinh lai kem extraInstruction) - tra ve ban nhap, chua luu. */
    @PostMapping("/generate")
    public AiGenerationResultDto generate(@PathVariable Long projectId, @RequestBody AiGenerateRequest request) {
        return aiTestCaseService.generate(projectId, request);
    }

    @PostMapping("/approve")
    public List<TestCaseDto> approve(@PathVariable Long projectId, @RequestBody List<TestCaseDto> drafts) {
        return aiTestCaseService.approve(projectId, drafts);
    }
}
