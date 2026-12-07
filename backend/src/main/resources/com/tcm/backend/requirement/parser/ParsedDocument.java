package com.tcm.backend.requirement.parser;

import com.tcm.common.enums.RequirementSource;

public record ParsedDocument(String fileName, RequirementSource source, String text) {
}
