package com.tcm.desktop.api;

final class Paths {
    private Paths() {
    }

    /** Thay {projectId} trong ApiPaths. */
    static String of(String template, long projectId) {
        return template.replace("{projectId}", String.valueOf(projectId));
    }
}
