package com.tcm.backend.testcase;

import com.tcm.backend.support.ApiTestSupport;
import com.tcm.common.api.ApiPaths;

import java.util.HashMap;
import java.util.Map;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Tien ich tao du lieu cho test tich hop Test Case / Test Run (TV3). */
public abstract class TestCaseTestSupport extends ApiTestSupport {

    protected long createProject(TestUser owner) throws Exception {
        String body = mvc.perform(as(owner, withJson(post(ApiPaths.PROJECTS),
                        toJson(Map.of("code", unique("P"), "name", "Du an TV3")))))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString(java.nio.charset.StandardCharsets.UTF_8);
        return readJson(body).get("id").asLong();
    }

    protected void addMember(TestUser manager, long projectId, TestUser member) throws Exception {
        mvc.perform(as(manager, post(ApiPaths.PROJECTS + "/" + projectId + "/members/" + member.id())))
                .andExpect(status().isOk());
    }

    protected long createModule(TestUser manager, long projectId, String name, Long parentId) throws Exception {
        Map<String, Object> m = new HashMap<>();
        m.put("name", name);
        m.put("parentId", parentId);
        String body = mvc.perform(as(manager, withJson(post(path(ApiPaths.MODULES, projectId)), toJson(m))))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString(java.nio.charset.StandardCharsets.UTF_8);
        return readJson(body).get("id").asLong();
    }

    protected long createRequirement(TestUser user, long projectId, String code) throws Exception {
        String body = mvc.perform(as(user, withJson(post(path(ApiPaths.REQUIREMENTS, projectId)),
                        toJson(Map.of("code", code, "title", "Yêu cầu " + code, "content", "Noi dung")))))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString(java.nio.charset.StandardCharsets.UTF_8);
        return readJson(body).get("id").asLong();
    }

    /** Tao Test Case; extra ghi de/bo sung truong (moduleId, priority, code...). */
    protected long createTestCase(TestUser user, long projectId, String name, Map<String, Object> extra) throws Exception {
        String body = mvc.perform(as(user, withJson(post(testCases(projectId)), testCaseJson(name, extra))))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString(java.nio.charset.StandardCharsets.UTF_8);
        return readJson(body).get("id").asLong();
    }

    protected String testCaseJson(String name, Map<String, Object> extra) throws Exception {
        Map<String, Object> m = new HashMap<>();
        m.put("name", name);
        m.put("steps", "1. Mo man hinh\n2. Thao tac");
        m.put("expectedResult", "He thong phan hoi dung");
        m.putAll(extra);
        return toJson(m);
    }

    protected static String testCases(long projectId) {
        return path(ApiPaths.TEST_CASES, projectId);
    }

    protected static String testRuns(long projectId) {
        return path(ApiPaths.TEST_RUNS, projectId);
    }

    protected static String path(String template, long projectId) {
        return template.replace("{projectId}", String.valueOf(projectId));
    }
}
