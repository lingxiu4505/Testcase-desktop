package com.tcm.backend.bug;

import com.tcm.backend.project.ProjectRepository;
import com.tcm.backend.requirement.RequirementRepository;
import com.tcm.backend.support.ApiTestSupport;
import com.tcm.backend.testcase.TestCase;
import com.tcm.backend.testcase.TestCaseRepository;
import com.tcm.backend.testrun.TestResult;
import com.tcm.backend.testrun.TestResultRepository;
import com.tcm.backend.testrun.TestRun;
import com.tcm.backend.testrun.TestRunRepository;
import com.tcm.backend.user.UserRepository;
import com.tcm.common.api.ApiPaths;
import com.tcm.common.enums.BugStatus;
import com.tcm.common.enums.Priority;
import com.tcm.common.enums.TestStatus;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.web.servlet.ResultActions;

import java.util.HashMap;
import java.util.Map;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Tien ich chung cho test tich hop cua TV4 (Bug, Dashboard). Test Case / Test Result duoc ghi thang
 * qua repository (chi de dung du lieu) de khong phu thuoc API cua mang TV3.
 */
public abstract class Tv4TestSupport extends ApiTestSupport {

    @Autowired
    protected ProjectRepository projectRepository;
    @Autowired
    protected UserRepository userRepository;
    @Autowired
    protected TestCaseRepository testCaseRepository;
    @Autowired
    protected TestRunRepository testRunRepository;
    @Autowired
    protected TestResultRepository testResultRepository;
    @Autowired
    protected RequirementRepository requirementRepository;

    protected long createProject(TestUser owner) throws Exception {
        String body = mvc.perform(as(owner, withJson(post(ApiPaths.PROJECTS),
                        toJson(Map.of("code", unique("P"), "name", "Du an TV4")))))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString(java.nio.charset.StandardCharsets.UTF_8);
        return readJson(body).get("id").asLong();
    }

    protected void addMember(TestUser manager, long projectId, TestUser member) throws Exception {
        mvc.perform(as(manager, post(ApiPaths.PROJECTS + "/" + projectId + "/members/" + member.id())))
                .andExpect(status().isOk());
    }

    /** Tao Test Case truc tiep trong DB. */
    protected long createTestCase(long projectId, TestUser creator, TestStatus status, TestUser assignee,
                                  Long requirementId) {
        TestCase tc = new TestCase();
        tc.setProject(projectRepository.findById(projectId).orElseThrow());
        tc.setCode(unique("TC"));
        tc.setName("Dang nhap sai mat khau");
        tc.setPrecondition("Da co tai khoan");
        tc.setSteps("1. Mo man hinh dang nhap\n2. Nhap sai mat khau\n3. Bam Dang nhap");
        tc.setTestData("user01 / sai123");
        tc.setExpectedResult("Hien thong bao sai mat khau");
        tc.setActualResult(status == TestStatus.FAIL ? "Ung dung bi treo" : null);
        tc.setPriority(Priority.HIGH);
        tc.setStatus(status);
        tc.setCreatedBy(userRepository.findById(creator.id()).orElseThrow());
        if (assignee != null) {
            tc.setAssignee(userRepository.findById(assignee.id()).orElseThrow());
        }
        if (requirementId != null) {
            tc.setRequirement(requirementRepository.findById(requirementId).orElseThrow());
        }
        return testCaseRepository.save(tc).getId();
    }

    /** Tao 1 Test Run chua 1 ket qua thuc thi (status, actualResult) cua Test Case. */
    protected long createResult(long projectId, long testCaseId, TestUser tester, TestStatus status, String actual) {
        TestRun run = new TestRun();
        run.setProject(projectRepository.findById(projectId).orElseThrow());
        run.setName(unique("Run"));
        run.setCreatedBy(userRepository.findById(tester.id()).orElseThrow());
        testRunRepository.save(run);
        TestResult r = new TestResult();
        r.setTestRun(run);
        r.setTestCase(testCaseRepository.findById(testCaseId).orElseThrow());
        r.setTester(userRepository.findById(tester.id()).orElseThrow());
        r.setStatus(status);
        r.setActualResult(actual);
        return testResultRepository.save(r).getId();
    }

    protected static String bugs(long projectId) {
        return ApiPaths.BUGS.replace("{projectId}", String.valueOf(projectId));
    }

    protected long createBug(TestUser reporter, long projectId, String title, String severity) throws Exception {
        Map<String, Object> m = new HashMap<>();
        m.put("title", title);
        m.put("severity", severity);
        m.put("priority", "HIGH");
        String body = mvc.perform(as(reporter, withJson(post(bugs(projectId)), toJson(m))))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString(java.nio.charset.StandardCharsets.UTF_8);
        return readJson(body).get("id").asLong();
    }

    protected ResultActions assign(TestUser who, long projectId, long bugId, TestUser developer) throws Exception {
        return mvc.perform(as(who, patch(bugs(projectId) + "/" + bugId + "/assign")
                .param("developerId", String.valueOf(developer.id()))));
    }

    protected ResultActions move(TestUser who, long projectId, long bugId, BugStatus target) throws Exception {
        return mvc.perform(as(who, patch(bugs(projectId) + "/" + bugId + "/status").param("status", target.name())));
    }
}
