package com.tcm.desktop.api;

import com.fasterxml.jackson.core.type.TypeReference;
import com.tcm.common.api.ApiError;
import com.tcm.common.api.ApiPaths;
import com.tcm.common.dto.BugDto;
import com.tcm.common.dto.BugHistoryDto;
import com.tcm.common.dto.TestCaseDto;
import com.tcm.common.enums.BugStatus;
import com.tcm.desktop.AppConfig;
import com.tcm.desktop.session.Session;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

/** TV4 - Goi REST quan ly loi (SRS 3.7). Goi tu UI phai boc trong FxAsync.run(...). */
public final class BugApi {

    private static final HttpClient RAW_HTTP = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(5))
            .build();

    private BugApi() {
    }

    public static List<BugDto> list(long projectId) {
        return ApiClient.get(base(projectId), new TypeReference<>() { });
    }

    public static BugDto get(long projectId, long bugId) {
        return ApiClient.get(base(projectId) + "/" + bugId, new TypeReference<>() { });
    }

    public static BugDto create(long projectId, BugDto dto) {
        return ApiClient.post(base(projectId), dto, new TypeReference<>() { });
    }

    public static BugDto update(long projectId, long bugId, BugDto dto) {
        return ApiClient.put(base(projectId) + "/" + bugId, dto, new TypeReference<>() { });
    }

    public static BugDto assign(long projectId, long bugId, long developerId) {
        return ApiClient.patch(base(projectId) + "/" + bugId + "/assign?developerId=" + developerId,
                new TypeReference<>() { });
    }

    public static BugDto transition(long projectId, long bugId, BugStatus target, String comment) {
        return ApiClient.patch(transitionPath(projectId, bugId, target, comment), new TypeReference<>() { });
    }

    public static List<BugHistoryDto> history(long projectId, long bugId) {
        return ApiClient.get(base(projectId) + "/" + bugId + "/history", new TypeReference<>() { });
    }

    /** Test Case cua du an (API mang TV3) - de chon Test Case khi bao loi va hien ma Test Case. */
    public static List<TestCaseDto> testCases(long projectId) {
        return ApiClient.get(Paths.of(ApiPaths.TEST_CASES, projectId), new TypeReference<>() { });
    }

    /** Tai anh minh chung (PNG/JPEG/GIF/WEBP) len loi; tra ve loi da cap nhat danh sach anh. */
    public static BugDto attach(long projectId, long bugId, Path file) {
        String boundary = "----tcm" + UUID.randomUUID().toString().replace("-", "");
        byte[] body;
        try {
            body = multipartBody(boundary, file.getFileName().toString(), imageContentType(file.getFileName().toString()),
                    Files.readAllBytes(file));
        } catch (IOException e) {
            throw new ApiException(0, "FILE_READ_ERROR", "Không đọc được tệp: " + file.getFileName());
        }
        HttpRequest req = authorized(HttpRequest.newBuilder(
                        URI.create(AppConfig.backendUrl() + base(projectId) + "/" + bugId + "/attachments"))
                .timeout(Duration.ofSeconds(60))
                .header("Accept", "application/json")
                .header("Content-Type", "multipart/form-data; boundary=" + boundary)
                .POST(HttpRequest.BodyPublishers.ofByteArray(body)))
                .build();
        HttpResponse<byte[]> res = send(req);
        try {
            return ApiClient.JSON.readValue(res.body(), BugDto.class);
        } catch (IOException e) {
            throw new ApiException(res.statusCode(), "BAD_RESPONSE", "Phản hồi từ máy chủ không hợp lệ");
        }
    }

    /** Tai noi dung anh minh chung theo id (ApiPaths.ATTACHMENTS/{id}). */
    public static byte[] downloadAttachment(long attachmentId) {
        HttpRequest req = authorized(HttpRequest.newBuilder(
                        URI.create(AppConfig.backendUrl() + ApiPaths.ATTACHMENTS + "/" + attachmentId))
                .timeout(Duration.ofSeconds(30))
                .header("Accept", "*/*")
                .GET())
                .build();
        return send(req).body();
    }

    // ------------------------------------------------------------------ Tien ich (package-private de test)

    static String transitionPath(long projectId, long bugId, BugStatus target, String comment) {
        String path = base(projectId) + "/" + bugId + "/status?status=" + target.name();
        if (comment != null && !comment.isBlank()) {
            path += "&comment=" + URLEncoder.encode(comment.strip(), StandardCharsets.UTF_8);
        }
        return path;
    }

    /** Content-Type theo duoi tep; backend chi nhan anh nen tep khac -> octet-stream (se bi tu choi ro rang). */
    static String imageContentType(String fileName) {
        String n = fileName.toLowerCase(Locale.ROOT);
        if (n.endsWith(".png")) {
            return "image/png";
        }
        if (n.endsWith(".jpg") || n.endsWith(".jpeg")) {
            return "image/jpeg";
        }
        if (n.endsWith(".gif")) {
            return "image/gif";
        }
        if (n.endsWith(".webp")) {
            return "image/webp";
        }
        return "application/octet-stream";
    }

    static byte[] multipartBody(String boundary, String fileName, String contentType, byte[] content) {
        try (ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            String safeName = fileName.replace("\"", "_").replace("\r", "_").replace("\n", "_");
            String header = "--" + boundary + "\r\n"
                    + "Content-Disposition: form-data; name=\"file\"; filename=\"" + safeName + "\"\r\n"
                    + "Content-Type: " + contentType + "\r\n\r\n";
            out.write(header.getBytes(StandardCharsets.UTF_8));
            out.write(content);
            out.write(("\r\n--" + boundary + "--\r\n").getBytes(StandardCharsets.UTF_8));
            return out.toByteArray();
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private static HttpRequest.Builder authorized(HttpRequest.Builder b) {
        if (Session.token() != null) {
            b.header("Authorization", "Bearer " + Session.token());
        }
        return b;
    }

    /** Gui request nhi phan; loi >= 400 doi sang ApiException giong ApiClient (NFR07). */
    private static HttpResponse<byte[]> send(HttpRequest req) {
        HttpResponse<byte[]> res;
        try {
            res = RAW_HTTP.send(req, HttpResponse.BodyHandlers.ofByteArray());
        } catch (IOException e) {
            throw ApiException.network();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw ApiException.network();
        }
        if (res.statusCode() >= 400) {
            throw toApiException(res.statusCode(), res.body());
        }
        return res;
    }

    static ApiException toApiException(int status, byte[] body) {
        if (body != null && body.length > 0) {
            try {
                return ApiException.from(ApiClient.JSON.readValue(body, ApiError.class));
            } catch (IOException ignored) {
                // khong phai ApiError -> thong bao mac dinh
            }
        }
        return switch (status) {
            case 401 -> new ApiException(401, "UNAUTHORIZED", "Phiên đăng nhập đã hết hạn, vui lòng đăng nhập lại");
            case 403 -> new ApiException(403, "FORBIDDEN", "Bạn không có quyền thực hiện thao tác này");
            case 404 -> new ApiException(404, "NOT_FOUND", "Không tìm thấy dữ liệu");
            case 413 -> new ApiException(413, "FILE_TOO_LARGE", "Tệp quá lớn (tối đa 20MB)");
            default -> new ApiException(status, "BAD_RESPONSE", "Phản hồi từ máy chủ không hợp lệ");
        };
    }

    private static String base(long projectId) {
        return Paths.of(ApiPaths.BUGS, projectId);
    }
}
