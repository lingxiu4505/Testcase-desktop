package com.tcm.common.dto;

import com.tcm.common.enums.RequirementSource;

import java.util.List;

/**
 * Luu ket qua import tai lieu (SRS 3.3): sau khi /extract tra text, nguoi dung tach thanh
 * 1 hoac nhieu yeu cau roi gui len. Moi yeu cau duoc gan chung source + sourceFile.
 * Trong tung RequirementDto chi dung: moduleId, code (de trong = tu sinh), title, content.
 */
public record RequirementImportRequest(
        RequirementSource source,
        String sourceFile,
        List<RequirementDto> requirements
) {
}
