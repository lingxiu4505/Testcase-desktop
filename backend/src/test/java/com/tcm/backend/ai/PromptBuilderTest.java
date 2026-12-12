package com.tcm.backend.ai;

import com.tcm.backend.requirement.Requirement;
import com.tcm.common.dto.AiGenerateRequest;
import com.tcm.common.enums.TestTechnique;
import org.junit.jupiter.api.Test;

import java.util.EnumSet;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

class PromptBuilderTest {

    /** Dung template that trong resources/prompts. */
    private final PromptBuilder builder = new PromptBuilder();

    @Test
    void fillsAllPlaceholdersOfRealTemplate() {
        String prompt = builder.build(requirement("REQ-01", "Đăng nhập", "Mat khau 8-20 ky tu"),
                request(EnumSet.of(TestTechnique.BOUNDARY_VALUE_ANALYSIS, TestTechnique.EQUIVALENCE_PARTITIONING),
                        true, 10, null));

        assertThat(prompt)
                .doesNotContain("{{")
                .contains("EQUIVALENCE_PARTITIONING, BOUNDARY_VALUE_ANALYSIS")
                .contains("hợp lệ (VALID) và không hợp lệ (INVALID)")
                .contains("Số Test Case tối đa: 10")
                .contains("=== YÊU CẦU REQ-01: Đăng nhập ===")
                .contains("Mat khau 8-20 ky tu")
                .doesNotContain("Gop y cua Tester");
    }

    @Test
    void dienNgayHienTaiDeAiTinhTuoiDung() throws Exception {
        java.time.Clock fixed = java.time.Clock.fixed(java.time.Instant.parse("2026-12-12T03:00:00Z"),
                java.time.ZoneId.of("Asia/Ho_Chi_Minh"));
        String template = new org.springframework.core.io.ClassPathResource("prompts/generate-testcases.txt")
                .getContentAsString(java.nio.charset.StandardCharsets.UTF_8);
        String prompt = new PromptBuilder(template, fixed).build(requirement("R", "T", "Phải đủ 13 tuổi"),
                request(EnumSet.of(TestTechnique.BOUNDARY_VALUE_ANALYSIS), true, null, null));

        assertThat(prompt).contains("Hôm nay là ngày 12/12/2026").doesNotContain("{{today}}");
    }

    @Test
    void validOnlyWhenInvalidCasesNotRequested() {
        String prompt = builder.build(requirement("R", "T", "C"),
                request(EnumSet.of(TestTechnique.DECISION_TABLE), false, null, null));

        assertThat(prompt).contains("Chỉ sinh trường hợp hợp lệ (VALID).").doesNotContain("INVALID).");
    }

    @Test
    void defaultAndClampedMaxCases() {
        assertThat(PromptBuilder.maxCases(null)).isEqualTo(PromptBuilder.DEFAULT_MAX_CASES);
        assertThat(PromptBuilder.maxCases(0)).isEqualTo(1);
        assertThat(PromptBuilder.maxCases(1000)).isEqualTo(PromptBuilder.MAX_CASES_LIMIT);
        assertThat(PromptBuilder.maxCases(7)).isEqualTo(7);
    }

    @Test
    void includesTesterFeedbackWhenRegenerating() {
        String prompt = builder.build(requirement("R", "T", "C"),
                request(EnumSet.of(TestTechnique.STATE_TRANSITION), true, null, "  Them TH het phien  "));

        assertThat(prompt).contains("Góp ý của Tester cho lần sinh lại: Them TH het phien");
    }

    @Test
    void truncatesVeryLongRequirementContent() {
        String longContent = "a".repeat(PromptBuilder.MAX_REQUIREMENT_CHARS + 500);

        String prompt = builder.build(requirement("R", "T", longContent),
                request(EnumSet.of(TestTechnique.EQUIVALENCE_PARTITIONING), true, null, null));

        assertThat(prompt).contains(PromptBuilder.TRUNCATED_NOTE.strip());
        assertThat(prompt).doesNotContain("a".repeat(PromptBuilder.MAX_REQUIREMENT_CHARS + 1));
        assertThat(prompt).contains("a".repeat(PromptBuilder.MAX_REQUIREMENT_CHARS));
    }

    @Test
    void userTextLookingLikePlaceholderIsNotExpanded() {
        PromptBuilder simple = new PromptBuilder("{{requirement_title}}|{{requirement_content}}|{{unknown}}");

        String prompt = simple.build(requirement("R", "Tieu de {{requirement_content}} $1", "NOI DUNG"),
                request(EnumSet.of(TestTechnique.EQUIVALENCE_PARTITIONING), true, null, null));

        assertThat(prompt).isEqualTo("Tieu de {{requirement_content}} $1|NOI DUNG|{{unknown}}");
    }

    @Test
    void retryPromptKeepsOriginalAndAsksForJsonOnly() {
        String retry = builder.buildRetry("PROMPT GOC");

        assertThat(retry).startsWith("PROMPT GOC").contains("KHÔNG phải JSON hợp lệ");
    }

    private static Requirement requirement(String code, String title, String content) {
        Requirement r = new Requirement();
        r.setCode(code);
        r.setTitle(title);
        r.setContent(content);
        return r;
    }

    private static AiGenerateRequest request(Set<TestTechnique> techniques, boolean invalid,
                                             Integer maxCases, String extra) {
        return new AiGenerateRequest(1L, techniques, invalid, maxCases, extra);
    }
}
