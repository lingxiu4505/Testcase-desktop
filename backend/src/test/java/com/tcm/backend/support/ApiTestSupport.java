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
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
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

    /** Mat khau ma newUser(...) dat cho tai khoan test sau khi doi mat khau tam. */
    protected static final String DEFAULT_PASSWORD = "secret123";

    /**
     * Admin cap tai khoan moi (POST /users) voi vai tro can test, roi doi mat khau tam sang
     * DEFAULT_PASSWORD de tai khoan dung duoc ngay (mustChangePassword = false).
     */
    protected TestUser newUser(Role role) throws Exception {
        CreatedUser created = createUserByAdmin(role);
        String tempToken = login(created.username(), created.temporaryPassword());
        mvc.perform(withJson(put(ApiPaths.USERS + "/me/password"),
                        toJson(Map.of("oldPassword", created.temporaryPassword(), "newPassword", DEFAULT_PASSWORD)))
                        .header("Authorization", bearer(tempToken)))
                .andExpect(status().isNoContent());
        return new TestUser(created.id(), created.username(), login(created.username(), DEFAULT_PASSWORD));
    }

    /** Admin tao tai khoan, CHUA doi mat khau tam (mustChangePassword = true). */
    protected CreatedUser createUserByAdmin(Role role) throws Exception {
        String username = unique("u");
        String body = mvc.perform(withJson(post(ApiPaths.USERS), toJson(Map.of("username", username,
                                "email", username + "@test.local", "fullName", "User " + username, "role", role.name())))
                        .header("Authorization", bearer(adminToken())))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString(java.nio.charset.StandardCharsets.UTF_8);
        JsonNode res = json.readTree(body);
        return new CreatedUser(res.get("user").get("id").asLong(), username, res.get("temporaryPassword").asText());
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

    public record CreatedUser(long id, String username, String temporaryPassword) {
    }
}
