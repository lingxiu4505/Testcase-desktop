package com.tcm.backend.ai;

import com.tcm.backend.requirement.Requirement;
import com.tcm.common.dto.AiGenerateRequest;
import com.tcm.common.enums.TestTechnique;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

/** Dien du lieu vao template resources/prompts/generate-testcases.txt */
@Component
public class PromptBuilder {

    static final int DEFAULT_MAX_CASES = 15;
    static final int MAX_CASES_LIMIT = 50;
    /** Gioi han do dai noi dung yeu cau gui sang AI (tranh vuot gioi han token / chi phi). */
    static final int MAX_REQUIREMENT_CHARS = 12_000;
    static final int MAX_EXTRA_INSTRUCTION_CHARS = 1_000;
    static final String TRUNCATED_NOTE = "\n...(nội dung yêu cầu đã được cắt bớt do quá dài)";

    private static final Pattern PLACEHOLDER = Pattern.compile("\\{\\{(\\w+)}}");

    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    private final String template;
    /** Ngay hien tai dua vao prompt: AI khong biet hom nay, de tu tinh tuoi / han su dung trong du lieu test. */
    private final Clock clock;

    public PromptBuilder() {
        this(loadTemplate());
    }

    PromptBuilder(String template) {
        this(template, Clock.systemDefaultZone());
    }

    PromptBuilder(String template, Clock clock) {
        this.template = template;
        this.clock = clock;
    }

    public String build(Requirement req, AiGenerateRequest options) {
        String techniques = options.techniques().stream()
                .sorted()
                .map(TestTechnique::name)
                .collect(Collectors.joining(", "));
        String validity = options.includeInvalidCases()
                ? "Sinh cả trường hợp hợp lệ (VALID) và không hợp lệ (INVALID)."
                : "Chỉ sinh trường hợp hợp lệ (VALID).";
        String extra = options.extraInstruction() == null || options.extraInstruction().isBlank()
                ? ""
                : "Góp ý của Tester cho lần sinh lại: "
                        + truncate(options.extraInstruction().strip(), MAX_EXTRA_INSTRUCTION_CHARS, "...");

        return fill(Map.of(
                "today", LocalDate.now(clock).format(DATE),
                "techniques", techniques,
                "validity_instruction", validity,
                "max_cases", String.valueOf(maxCases(options.maxCases())),
                "extra_instruction", extra,
                "requirement_code", nullToEmpty(req.getCode()),
                "requirement_title", nullToEmpty(req.getTitle()),
                "requirement_content", truncate(nullToEmpty(req.getContent()).strip(),
                        MAX_REQUIREMENT_CHARS, TRUNCATED_NOTE)));
    }

    /** Nhac lai AI khi lan truoc tra ve JSON hong (AiTestCaseService thu lai 1 lan). */
    public String buildRetry(String originalPrompt) {
        return originalPrompt + "\n\nLƯU Ý: Phản hồi trước của bạn KHÔNG phải JSON hợp lệ. "
                + "Hãy trả lời lại CHỈ bằng một mảng JSON đúng định dạng trên, không kèm bất kỳ văn bản nào khác.";
    }

    static int maxCases(Integer requested) {
        if (requested == null) {
            return DEFAULT_MAX_CASES;
        }
        return Math.max(1, Math.min(MAX_CASES_LIMIT, requested));
    }

    /** Thay placeholder trong 1 luot: gia tri chua "{{...}}" (do nguoi dung nhap) khong bi thay tiep. */
    private String fill(Map<String, String> values) {
        Matcher m = PLACEHOLDER.matcher(template);
        StringBuilder sb = new StringBuilder();
        while (m.find()) {
            String value = values.getOrDefault(m.group(1), m.group());
            m.appendReplacement(sb, Matcher.quoteReplacement(value));
        }
        m.appendTail(sb);
        return sb.toString();
    }

    private static String truncate(String s, int max, String note) {
        return s.length() <= max ? s : s.substring(0, max) + note;
    }

    private static String nullToEmpty(String s) {
        return s == null ? "" : s;
    }

    private static String loadTemplate() {
        try {
            return new ClassPathResource("prompts/generate-testcases.txt").getContentAsString(StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}
