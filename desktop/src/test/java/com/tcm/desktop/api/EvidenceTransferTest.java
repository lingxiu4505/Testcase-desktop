package com.tcm.desktop.api;

import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Tai len / tai ve minh chung qua tep (stream) voi server HTTP gia lap tren may. */
class EvidenceTransferTest {

    @TempDir
    Path dir;

    private HttpServer server;
    private String oldUrl;
    private final AtomicReference<byte[]> received = new AtomicReference<>();
    private final AtomicReference<String> receivedType = new AtomicReference<>();
    private static final byte[] VIDEO = "\0\0\0\u0020ftypisom-noi-dung-video".getBytes(StandardCharsets.ISO_8859_1);

    @BeforeEach
    void start() throws IOException {
        server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext(com.tcm.common.api.ApiPaths.ATTACHMENTS, ex -> {
            byte[] body;
            int status;
            if ("POST".equals(ex.getRequestMethod())) {
                received.set(ex.getRequestBody().readAllBytes());
                receivedType.set(ex.getRequestHeaders().getFirst("Content-Type"));
                body = "42".getBytes(StandardCharsets.UTF_8);
                status = 200;
            } else if (ex.getRequestURI().getPath().endsWith("/7")) {
                body = VIDEO;
                status = 200;
            } else {
                body = ("{\"status\":404,\"code\":\"NOT_FOUND\",\"message\":\"Attachment #9 không tồn tại\","
                        + "\"details\":[]}").getBytes(StandardCharsets.UTF_8);
                status = 404;
            }
            ex.sendResponseHeaders(status, body.length);
            ex.getResponseBody().write(body);
            ex.close();
        });
        server.start();
        oldUrl = System.getProperty("tcm.backend.url");
        System.setProperty("tcm.backend.url", "http://127.0.0.1:" + server.getAddress().getPort());
    }

    @AfterEach
    void stop() {
        server.stop(0);
        if (oldUrl == null) {
            System.clearProperty("tcm.backend.url");
        } else {
            System.setProperty("tcm.backend.url", oldUrl);
        }
    }

    @Test
    void taiLenVideo_guiMultipartDungNoiDungTep() throws IOException {
        Path file = dir.resolve("quay màn hình.mp4");
        Files.write(file, VIDEO);

        Long id = TestRunApi.uploadEvidence(5L, file);

        assertEquals(42L, id);
        assertTrue(receivedType.get().startsWith("multipart/form-data; boundary="));
        String body = new String(received.get(), StandardCharsets.ISO_8859_1);
        assertTrue(body.contains("Content-Type: video/mp4\r\n\r\n"));
        assertTrue(body.contains(new String(VIDEO, StandardCharsets.ISO_8859_1) + "\r\n--"));
        assertTrue(body.contains("filename*=UTF-8''quay%20m%C3%A0n%20h%C3%ACnh.mp4"));
    }

    @Test
    void taiVeVaoTep_vaLoiKhongGhiVaoTep() throws IOException {
        Path target = dir.resolve("video.mp4");
        assertEquals(target, TestRunApi.downloadAttachmentTo(7L, target));
        assertArrayEquals(VIDEO, Files.readAllBytes(target));

        Path missing = dir.resolve("khong-co.mp4");
        ApiException e = assertThrows(ApiException.class, () -> BugApi.downloadAttachmentTo(9L, missing));
        assertEquals(404, e.status());
        assertEquals("Attachment #9 không tồn tại", e.getMessage());
        assertFalse(Files.exists(missing) && Files.size(missing) > 0, "noi dung loi khong duoc ghi vao tep");
    }

    @Test
    void tepKhongTonTai_baoLoiTiengViet() {
        ApiException e = assertThrows(ApiException.class,
                () -> TestRunApi.uploadEvidence(5L, dir.resolve("mat.mp4")));
        assertEquals("FILE_READ_ERROR", e.code());
    }

    @Test
    void timeoutTaiLenTangTheoDungLuong_vaContentTypeVideo() {
        assertEquals(Duration.ofSeconds(60), BugApi.uploadTimeout(0));
        assertEquals(Duration.ofSeconds(60 + 400), BugApi.uploadTimeout(100L * 1024 * 1024));
        assertEquals("video/mp4", TestRunApi.evidenceContentType("a.MP4"));
        assertEquals("video/mp4", TestRunApi.evidenceContentType("a.m4v"));
        assertEquals("video/webm", TestRunApi.evidenceContentType("a.webm"));
        assertEquals("image/png", TestRunApi.evidenceContentType("a.png"));
        assertEquals("application/octet-stream", TestRunApi.evidenceContentType("a.mov"));
    }
}
