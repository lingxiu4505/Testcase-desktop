package com.tcm.common.dto;

import com.tcm.common.enums.TestTechnique;

import java.util.Set;

/** Yeu cau sinh Test Case bang AI (SRS 3.4). */
public record AiGenerateRequest(
        Long requirementId,
        Set<TestTechnique> techniques,
        boolean includeInvalidCases,
        Integer maxCases,
        String extraInstruction   // dung khi "yeu cau AI sinh lai" kem gop y
) {
}
