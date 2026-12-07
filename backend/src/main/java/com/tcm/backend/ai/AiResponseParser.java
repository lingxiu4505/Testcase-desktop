package com.tcm.backend.ai;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.tcm.common.dto.TestCaseDto;
import com.tcm.common.enums.Priority;
import com.tcm.common.enums.ReviewStatus;
import com.tcm.common.enums.TestCaseOrigin;
import com.tcm.common.enums.TestCaseType;
import com.tcm.common.enums.TestStatus;
import com.tcm.common.enums.TestTechnique;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

/** Chuyen JSON do AI tra ve thanh danh sach ban nhap Test Case (chua luu DB). */
@Component
@RequiredArgsConstructor
public class AiResponseParser {

    private final ObjectMapper objectMapper;

    public List<TestCaseDto> parse(String raw, Long requirementId, String requirementCode) {
        if (raw == null || raw.isBlank()) {
            throw AiException.badResponse("phan hoi rong");
        }
        JsonNode root;
        try {
            root = objectMapper.readTree(stripCodeFence(raw));
        } catch (JsonProcessingException e) {
            throw AiException.badResponse("JSON khong hop le");
        }
        if (root.isObject() && root.has("testCases")) {
            root = root.get("testCases");
        }
        if (!root.isArray()) {
            throw AiException.badResponse("can mot mang JSON");
        }
        List<TestCaseDto> drafts = new ArrayList<>();
        for (JsonNode n : root) {
            // Bo qua phan tu khong phai object hoac thieu ten (khong the luu thanh Test Case)
            if (!n.isObject() || n.path("name").asText("").isBlank()) {
                continue;
            }
            drafts.add(new TestCaseDto(
                    null, null,
                    n.path("name").asText(),
                    requirementId, requirementCode, null,
                    n.path("precondition").asText(null),
                    joinSteps(n.path("steps")),
                    n.path("testData").asText(null),
                    n.path("expectedResult").asText(),
                    null,
                    enumOr(Priority.class, n.path("priority").asText(), Priority.MEDIUM),
                    TestStatus.NOT_RUN,
                    enumOr(TestCaseType.class, n.path("type").asText(), TestCaseType.VALID),
                    enumOr(TestTechnique.class, n.path("technique").asText(), null),
                    TestCaseOrigin.AI_GENERATED,
                    ReviewStatus.PENDING,
                    null));
        }
        if (drafts.isEmpty()) {
            throw AiException.badResponse("khong co Test Case nao hop le");
        }
        return drafts;
    }

    static String stripCodeFence(String raw) {
        String s = raw.strip();
        if (s.startsWith("```")) {
            s = s.substring(s.indexOf('\n') + 1);
            int end = s.lastIndexOf("```");
            if (end >= 0) {
                s = s.substring(0, end);
            }
        }
        return s.strip();
    }

    private static String joinSteps(JsonNode steps) {
        if (!steps.isArray()) {
            return steps.asText("");
        }
        StringBuilder sb = new StringBuilder();
        int i = 1;
        for (JsonNode step : steps) {
            sb.append(i++).append(". ").append(step.asText()).append('\n');
        }
        return sb.toString().strip();
    }

    private static <E extends Enum<E>> E enumOr(Class<E> type, String value, E fallback) {
        try {
            return Enum.valueOf(type, value.trim().toUpperCase());
        } catch (IllegalArgumentException | NullPointerException e) {
            return fallback;
        }
    }
}
