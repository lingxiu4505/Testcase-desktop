package com.tcm.common.dto;

import java.util.List;

/** Ket qua mot lan sinh: danh sach ban nhap cho Tester duyet (NFR08). */
public record AiGenerationResultDto(
        Long jobId,
        String provider,
        String model,
        List<TestCaseDto> drafts
) {
}
