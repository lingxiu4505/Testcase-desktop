package com.tcm.backend.support;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.tcm.common.api.ApiPaths;
import com.tcm.common.enums.Role;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Lop co so cho test tich hop REST: khoi dong context day du (H2 + Flyway), goi API that qua MockMvc
 * voi JWT that. DB dung chung giua cac test -> moi test tu tao du lieu voi ten duy nhat (unique()).
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
public abstract class ApiTestSupport {

    private static final AtomicInteger SEQ = new AtomicInteger();

    @Autowired
    protected MockMvc mvc;

    @Autowired
    protected ObjectMapper json;

    /** Ten duy nhat trong ca phien test (H2 dung chung giua cac lop test). */
    protected static String unique(String prefix) {
        return prefix + System.nanoTime() % 100_000 + "_" + SEQ.incrementAndGet();
    }

    protected String adminToken() throws Exception {
        return login("admin", "admin123");
    }

    protected TestUser admin() throws Exception {
        String token = adminToken();
        String me = mvc.perform(get(ApiPaths.USERS + "/me").header("Authorization", bearer(token)))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString(java.nio.charset.StandardCharsets.UTF_8);
        return new TestUser(json.readTree(me).get("id").asLong(), "admin", token);
    }

    protected String login(String username, String password) throws Exception {
        String body = mvc.perform(post(ApiPaths.AUTH + "/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(toJson(Map.of("username", username, "password", password))))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString(java.nio.charset.StandardCharsets.UTF_8);
        return json.readTree(body).get("accessToken").asText();
    }

    /** Dang ky tai khoan moi (mat khau "secret123") roi Admin doi sang vai tro can test. */
    protected TestUser newUser(Role role) throws Exception {
        String username = unique("u");
        String body = mvc.perform(post(ApiPaths.AUTH + "/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(toJson(Map.of("username", username, "email", username + "@test.local",
                                "password", "secret123", "fullName", "User " + username))))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString(java.nio.charset.StandardCharsets.UTF_8);
        long id = json.readTree(body).get("user").get("id").asLong();
        if (role != Role.TESTER) {
            mvc.perform(patch(ApiPaths.USERS + "/" + id + "/role").param("role", role.name())
                            .header("Authorization", bearer(adminToken())))
                    .andExpect(status().isOk());
        }
        return new TestUser(id, username, login(username, "secret123"));
    }

    protected static String bearer(String token) {
        return "Bearer " + token;
    }

    protected static MockHttpServletRequestBuilder as(TestUser user, MockHttpServletRequestBuilder req) {
        return req.header("Authorization", bearer(user.token()));
    }

    protected static MockHttpServletRequestBuilder withJson(MockHttpServletRequestBuilder req, String body) {
        return req.contentType(MediaType.APPLICATION_JSON).content(body);
    }

    protected String toJson(Object value) throws Exception {
        return json.writeValueAsString(value);
    }

    protected JsonNode readJson(String body) throws Exception {
        return json.readTree(body);
    }

    public record TestUser(long id, String username, String token) {
    }
}
