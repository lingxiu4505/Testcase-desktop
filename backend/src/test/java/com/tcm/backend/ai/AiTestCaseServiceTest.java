package com.tcm.backend.ai;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.tcm.backend.project.Project;
import com.tcm.backend.requirement.Requirement;
import com.tcm.backend.requirement.RequirementService;
import com.tcm.backend.shared.BusinessException;
import com.tcm.backend.testcase.TestCaseService;
import com.tcm.backend.user.User;
import com.tcm.common.dto.AiGenerateRequest;
import com.tcm.common.dto.AiGenerationResultDto;
import com.tcm.common.enums.ReviewStatus;
import com.tcm.common.enums.TestTechnique;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import java.util.function.Supplier;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** Khong goi AI that: dung FakeAiProvider tra ve cac phan hoi dat truoc. */
class AiTestCaseServiceTest {

    private static final String GOOD_JSON = """
            [{"name":"Dang nhap dung","technique":"EQUIVALENCE_PARTITIONING","type":"VALID",
              "steps":["Mo form","Nhap dung"],"expectedResult":"Vao trang chu","priority":"HIGH"}]""";

    private final FakeAiProvider ai = new FakeAiProvider();
    private final AiGenerationJobRepository jobRepository = mock(AiGenerationJobRepository.class);
    private final RequirementService requirementService = mock(RequirementService.class);
    private final TestCaseService testCaseService = mock(TestCaseService.class);
    private final PromptBuilder promptBuilder = new PromptBuilder("PROMPT {{requirement_code}}");

    private AiTestCaseService service;
    private Requirement requirement;

    @BeforeEach
    void setUp() {
        service = new AiTestCaseService(ai, promptBuilder, new AiResponseParser(new ObjectMapper()),
                jobRepository, requirementService, testCaseService);

        Project project = new Project();
        ReflectionTestUtils.setField(project, "id", 1L);
        requirement = new Requirement();
        ReflectionTestUtils.setField(requirement, "id", 5L);
        requirement.setProject(project);
        requirement.setCode("REQ-005");
        requirement.setTitle("Đăng nhập");
        requirement.setContent("...");
        when(requirementService.get(1L, 5L)).thenReturn(requirement);
        when(jobRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        User tester = new User();
        SecurityContextHolder.getContext()
                .setAuthentication(new UsernamePasswordAuthenticationToken(tester, null, List.of()));
    }

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void returnsPendingDraftsWithoutRetryWhenJsonIsValid() {
        ai.reply(GOOD_JSON);

        AiGenerationResultDto res = service.generate(1L, request());

        assertThat(ai.prompts).containsExactly("PROMPT REQ-005");
        assertThat(res.provider()).isEqualTo("fake");
        assertThat(res.drafts()).singleElement().satisfies(d -> {
            assertThat(d.requirementId()).isEqualTo(5L);
            assertThat(d.requirementCode()).isEqualTo("REQ-005");
            assertThat(d.reviewStatus()).isEqualTo(ReviewStatus.PENDING);
        });
        assertThat(savedJob().getStatus()).isEqualTo("SUCCESS");
    }

    @Test
    void retriesOnceWhenAiReturnsBrokenJson() {
        ai.reply("Day la cac test case: [{ hong");
        ai.reply(GOOD_JSON);

        AiGenerationResultDto res = service.generate(1L, request());

        assertThat(res.drafts()).hasSize(1);
        assertThat(ai.prompts).hasSize(2);
        assertThat(ai.prompts.get(1)).startsWith("PROMPT REQ-005").contains("KHÔNG phải JSON hợp lệ");
        AiGenerationJob job = savedJob();
        assertThat(job.getStatus()).isEqualTo("SUCCESS");
        assertThat(job.getRawResponse()).contains("LẦN 1").contains("[{ hong").contains("Dang nhap dung");
    }

    @Test
    void failsAfterSecondBrokenResponseAndLogsFailedJob() {
        ai.reply("khong phai json");
        ai.reply("[]");

        assertThatThrownBy(() -> service.generate(1L, request()))
                .isInstanceOf(AiException.class)
                .extracting("code").isEqualTo("AI_BAD_RESPONSE");

        assertThat(ai.prompts).hasSize(2);
        AiGenerationJob job = savedJob();
        assertThat(job.getStatus()).isEqualTo("FAILED");
        assertThat(job.getErrorMessage()).contains("không đúng định dạng");
    }

    @Test
    void networkErrorIsNotRetried() {
        ai.fail(() -> AiException.network(new RuntimeException("timeout")));

        assertThatThrownBy(() -> service.generate(1L, request()))
                .isInstanceOf(AiException.class)
                .extracting("code").isEqualTo("AI_NETWORK_ERROR");

        assertThat(ai.prompts).hasSize(1);
        assertThat(savedJob().getStatus()).isEqualTo("FAILED");
    }

    @Test
    void requiresAtLeastOneTechnique() {
        AiGenerateRequest req = new AiGenerateRequest(5L, Set.of(), true, null, null);

        assertThatThrownBy(() -> service.generate(1L, req)).isInstanceOf(BusinessException.class)
                .extracting("code").isEqualTo("NO_TECHNIQUE");
        assertThat(ai.prompts).isEmpty();
    }

    @Test
    void requiresRequirement() {
        AiGenerateRequest req = new AiGenerateRequest(null, EnumSet.of(TestTechnique.DECISION_TABLE), true, null, null);

        assertThatThrownBy(() -> service.generate(1L, req)).isInstanceOf(BusinessException.class)
                .extracting("code").isEqualTo("NO_REQUIREMENT");
    }

    @Test
    void approveRejectsEmptySelection() {
        assertThatThrownBy(() -> service.approve(1L, List.of())).isInstanceOf(BusinessException.class);
        verify(testCaseService, never()).saveApprovedAiDrafts(any(), any());
    }

    private static AiGenerateRequest request() {
        return new AiGenerateRequest(5L, EnumSet.of(TestTechnique.EQUIVALENCE_PARTITIONING), true, null, null);
    }

    private AiGenerationJob savedJob() {
        ArgumentCaptor<AiGenerationJob> captor = ArgumentCaptor.forClass(AiGenerationJob.class);
        verify(jobRepository).save(captor.capture());
        return captor.getValue();
    }

    /** AiProvider gia: tra lan luot cac phan hoi/loi da dat, ghi lai prompt nhan duoc. */
    static class FakeAiProvider implements AiProvider {
        final List<String> prompts = new ArrayList<>();
        private final Deque<Supplier<String>> answers = new ArrayDeque<>();

        void reply(String raw) {
            answers.add(() -> raw);
        }

        void fail(Supplier<AiException> error) {
            answers.add(() -> {
                throw error.get();
            });
        }

        @Override
        public String name() {
            return "fake";
        }

        @Override
        public String model() {
            return "fake-model";
        }

        @Override
        public String complete(String prompt) {
            prompts.add(prompt);
            if (answers.isEmpty()) {
                throw new AssertionError("Goi AI nhieu hon du kien");
            }
            return answers.poll().get();
        }
    }
}
