package com.tcm.desktop.api;

import com.fasterxml.jackson.core.type.TypeReference;
import com.tcm.common.api.ApiPaths;
import com.tcm.common.dto.AiGenerateRequest;
import com.tcm.common.dto.AiGenerationResultDto;
import com.tcm.common.dto.TestCaseDto;

import java.util.List;

public final class AiApi {
    private AiApi() {
    }

    public static AiGenerationResultDto generate(long projectId, AiGenerateRequest req) {
        return ApiClient.post(Paths.of(ApiPaths.AI_GENERATION, projectId) + "/generate", req, new TypeReference<>() { });
    }

    public static List<TestCaseDto> approve(long projectId, List<TestCaseDto> drafts) {
        return ApiClient.post(Paths.of(ApiPaths.AI_GENERATION, projectId) + "/approve", drafts, new TypeReference<>() { });
    }
}
