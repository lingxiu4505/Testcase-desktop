package com.tcm.desktop.api;

import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.assertTrue;

class RequirementApiTest {

    @Test
    void multipartBodyHasFilePartWithUtf8FileName() {
        byte[] body = RequirementApi.multipartBody("BOUND", "Yêu cầu \"v1\".docx", "NOI DUNG".getBytes());
        String s = new String(body, StandardCharsets.UTF_8);

        assertTrue(s.startsWith("--BOUND\r\n"));
        assertTrue(s.contains("name=\"file\"; filename=\"Yêu cầu _v1_.docx\""));
        assertTrue(s.contains("filename*=UTF-8''Y%C3%AAu%20c%E1%BA%A7u%20%22v1%22.docx"));
        assertTrue(s.contains("\r\n\r\nNOI DUNG\r\n--BOUND--\r\n"));
    }
}
