package com.tcm.common.api;

/** Duong dan REST dung chung cho backend (@RequestMapping) va desktop (ApiClient). */
public final class ApiPaths {
    public static final String BASE = "/api/v1";

    public static final String AUTH = BASE + "/auth";
    public static final String USERS = BASE + "/users";
    public static final String PROJECTS = BASE + "/projects";
    public static final String MODULES = BASE + "/projects/{projectId}/modules";
    public static final String ASSIGNMENTS = BASE + "/projects/{projectId}/assignments";
    public static final String REQUIREMENTS = BASE + "/projects/{projectId}/requirements";
    public static final String AI_GENERATION = BASE + "/projects/{projectId}/ai";
    public static final String TEST_CASES = BASE + "/projects/{projectId}/test-cases";
    public static final String TEST_RUNS = BASE + "/projects/{projectId}/test-runs";
    public static final String BUGS = BASE + "/projects/{projectId}/bugs";
    public static final String REPORTS = BASE + "/projects/{projectId}/reports";
    public static final String ATTACHMENTS = BASE + "/attachments";

    private ApiPaths() {
    }
}
