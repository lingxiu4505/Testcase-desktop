package com.tcm.backend.storage;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.tcm.common.api.ApiPaths;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.test.context.ActiveProfiles;

import java.io.ByteArrayOutputStream;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Tep vuot gioi han multipart cua servlet container -> 413 FILE_TOO_LARGE (truoc day 500).
 * Chay server that (MockMvc khong ap gioi han multipart); ha gioi han xuong vai KB de test nhanh.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT, properties = {
        "spring.servlet.multipart.max-file-size=4KB",
        "spring.servlet.multipart.max-request-size=6KB"})
@ActiveProfiles("test")
class MultipartLimitIntegrationTest {

    @LocalServerPort
    private int port;

    @Autowired
    private ObjectMapper json;

    private final HttpClient http = HttpClient.newHttpClient();

    @Test
    void vuotGioiHanMultipart_tra413CoThongBaoTiengViet() throws Exception {
        String token = login();
        String boundary = "----tcmtest";
        ByteArrayOutputStream body = new ByteArrayOutputStream();
        body.write(("--" + boundary + "\r\nContent-Disposition: form-data; name=\"file\"; filename=\"to.mp4\"\r\n"
                + "Content-Type: video/mp4\r\n\r\n").getBytes(StandardCharsets.UTF_8));
        body.write(FileStorageServiceTest.mp4("isom"));
        body.write(new byte[5 * 1024]);
        body.write(("\r\n--" + boundary + "--\r\n").getBytes(StandardCharsets.UTF_8));

        HttpResponse<String> res = http.send(HttpRequest.newBuilder(
                        URI.create(url(ApiPaths.ATTACHMENTS + "?ownerType=BUG&ownerId=1")))
                .header("Authorization", "Bearer " + token)
                .header("Content-Type", "multipart/form-data; boundary=" + boundary)
                .POST(HttpRequest.BodyPublishers.ofByteArray(body.toByteArray()))
                .build(), HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));

        assertThat(res.statusCode()).isEqualTo(413);
        JsonNode error = json.readTree(res.body());
        assertThat(error.get("code").asText()).isEqualTo("FILE_TOO_LARGE");
        assertThat(error.get("message").asText()).isEqualTo("Tệp quá lớn - ảnh tối đa 20MB, video tối đa 100MB");
    }

    private String login() throws Exception {
        HttpResponse<String> res = http.send(HttpRequest.newBuilder(URI.create(url(ApiPaths.AUTH + "/login")))
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(
                        json.writeValueAsString(Map.of("username", "admin", "password", "admin123"))))
                .build(), HttpResponse.BodyHandlers.ofString());
        assertThat(res.statusCode()).isEqualTo(200);
        return json.readTree(res.body()).get("accessToken").asText();
    }

    private String url(String path) {
        return "http://localhost:" + port + path;
    }
}
