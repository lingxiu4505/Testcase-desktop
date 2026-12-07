package com.tcm.backend.ai;

import com.tcm.backend.requirement.Requirement;
import com.tcm.common.dto.AiGenerateRequest;
import com.tcm.common.enums.TestTechnique;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.stream.Collectors;

/** Dien du lieu vao template resources/prompts/generate-testcases.txt */
@Component
public class PromptBuilder {

    private static final int DEFAULT_MAX_CASES = 15;
    private final String template;

    public PromptBuilder() {
        try {
            template = new ClassPathResource("prompts/generate-testcases.txt")
                    .getContentAsString(StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    public String build(Requirement req, AiGenerateRequest options) {
        String techniques = options.techniques().stream()
                .map(TestTechnique::name)
                .collect(Collectors.joining(", "));
        String validity = options.includeInvalidCases()
                ? "Sinh ca truong hop hop le (VALID) va khong hop le (INVALID)."
                : "Chi sinh truong hop hop le (VALID).";
        String extra = options.extraInstruction() == null || options.extraInstruction().isBlank()
                ? ""
                : "Gop y cua Tester cho lan sinh lai: " + options.extraInstruction();

        return template
                .replace("{{techniques}}", techniques)
                .replace("{{validity_instruction}}", validity)
                .replace("{{max_cases}}", String.valueOf(options.maxCases() == null ? DEFAULT_MAX_CASES : options.maxCases()))
                .replace("{{extra_instruction}}", extra)
                .replace("{{requirement_code}}", req.getCode())
                .replace("{{requirement_title}}", req.getTitle())
                .replace("{{requirement_content}}", req.getContent());
    }
}
