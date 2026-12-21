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

    /** Tai minh chung (anh PNG/JPEG/GIF/WEBP hoac video MP4/WEBM) len loi; tra ve loi da cap nhat danh sach. */
    public static BugDto attach(long projectId, long bugId, Path file) {
        HttpResponse<byte[]> res = postFile(base(projectId) + "/" + bugId + "/attachments", file,
                TestRunApi.evidenceContentType(file.getFileName().toString()));
        try {
            return ApiClient.JSON.readValue(res.body(), BugDto.class);
        } catch (IOException e) {
            throw new ApiException(res.statusCode(), "BAD_RESPONSE", "Phản hồi từ máy chủ không hợp lệ");
        }
    }

    /** Tai noi dung anh minh chung theo id (ApiPaths.ATTACHMENTS/{id}) - chi dung cho anh (<= 20MB). */
    public static byte[] downloadAttachment(long attachmentId) {
        HttpRequest req = authorized(HttpRequest.newBuilder(
                        URI.create(AppConfig.backendUrl() + ApiPaths.ATTACHMENTS + "/" + attachmentId))
                .timeout(Duration.ofSeconds(60))
                .header("Accept", "*/*")
                .GET())
                .build();
        return send(req).body();
    }

    /** Xoa minh chung (nguoi tai len hoac PM; Admin bi chan o backend). */
    public static void deleteAttachment(long attachmentId) {
        ApiClient.delete(ApiPaths.ATTACHMENTS + "/" + attachmentId);
    }

    // ------------------------------------------------------------------ HTTP tep lon (dung chung voi TestRunApi)

    /**
     * POST multipart 1 tep (part "file") ma khong doc ca tep vao RAM: noi dung doc dan tu dia
     * (BodyPublishers.ofFile). Timeout tang theo dung luong de video 100MB qua mang cham van kip.
     */
    static HttpResponse<byte[]> postFile(String path, Path file, String contentType) {
        String boundary = "----tcm" + UUID.randomUUID().toString().replace("-", "");
        String fileName = file.getFileName().toString();
        HttpRequest.BodyPublisher body;
        long size;
        try {
            size = Files.size(file);
            body = HttpRequest.BodyPublishers.concat(
                    HttpRequest.BodyPublishers.ofByteArray(multipartHead(boundary, fileName, contentType)),
                    HttpRequest.BodyPublishers.ofFile(file),
                    HttpRequest.BodyPublishers.ofByteArray(multipartTail(boundary)));
        } catch (IOException e) {
            throw new ApiException(0, "FILE_READ_ERROR", "Không đọc được tệp: " + fileName);
        }
        HttpRequest req = authorized(HttpRequest.newBuilder(URI.create(AppConfig.backendUrl() + path))
                .timeout(uploadTimeout(size))
                .header("Accept", "application/json")
                .header("Content-Type", "multipart/form-data; boundary=" + boundary)
                .POST(body))
                .build();
        return send(req);
    }

    /**
     * Tai minh chung ve tep {@code target} (BodyHandlers.ofFile - ghi dan xuong dia, khong giu trong RAM).
     * Loi HTTP -> ApiException (noi dung loi khong bi ghi vao target).
     */
    public static Path downloadAttachmentTo(long attachmentId, Path target) {
        HttpRequest req = authorized(HttpRequest.newBuilder(
                        URI.create(AppConfig.backendUrl() + ApiPaths.ATTACHMENTS + "/" + attachmentId))
                .timeout(Duration.ofSeconds(120))
                .header("Accept", "*/*")
                .GET())
                .build();
        HttpResponse<Object> res;
        try {
            res = RAW_HTTP.send(req, info -> info.statusCode() >= 400
                    ? HttpResponse.BodySubscribers.mapping(HttpResponse.BodySubscribers.ofByteArray(), b -> (Object) b)
                    : HttpResponse.BodySubscribers.mapping(HttpResponse.BodySubscribers.ofFile(target), p -> (Object) p));
        } catch (IOException e) {
            throw ApiException.network();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw ApiException.network();
        }
        if (res.statusCode() >= 400) {
            throw toApiException(res.statusCode(), (byte[]) res.body());
        }
        return target;
    }

    /** 60 giay + 1 giay moi 256KB (video 100MB ~ 7 phut) - du cho mang noi bo cham. */
    static Duration uploadTimeout(long sizeBytes) {
        return Duration.ofSeconds(60 + Math.max(0, sizeBytes) / (256 * 1024));
    }

    // ------------------------------------------------------------------ Tien ich (package-private de test)

    static String transitionPath(long projectId, long bugId, BugStatus target, String comment) {
        String path = base(projectId) + "/" + bugId + "/status?status=" + target.name();
        if (comment != null && !comment.isBlank()) {
            path += "&comment=" + URLEncoder.encode(comment.strip(), StandardCharsets.UTF_8);
        }
        return path;
    }

    /** Content-Type anh theo duoi tep (tep khac -> octet-stream). Tai len dung TestRunApi.evidenceContentType. */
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
            out.write(multipartHead(boundary, fileName, contentType));
            out.write(content);
            out.write(multipartTail(boundary));
            return out.toByteArray();
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    /** Phan dau multipart; ten tep co dau tieng Viet gui them filename* (UTF-8). */
    static byte[] multipartHead(String boundary, String fileName, String contentType) {
        String safeName = fileName.replace("\"", "_").replace("\r", "_").replace("\n", "_");
        return ("--" + boundary + "\r\n"
                + "Content-Disposition: form-data; name=\"file\"; filename=\"" + safeName + "\"; filename*=UTF-8''"
                + URLEncoder.encode(fileName, StandardCharsets.UTF_8).replace("+", "%20") + "\r\n"
                + "Content-Type: " + contentType + "\r\n\r\n").getBytes(StandardCharsets.UTF_8);
    }

    static byte[] multipartTail(String boundary) {
        return ("\r\n--" + boundary + "--\r\n").getBytes(StandardCharsets.UTF_8);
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
            case 413 -> new ApiException(413, "FILE_TOO_LARGE", "Tệp quá lớn - ảnh tối đa 20MB, video tối đa 100MB");
            default -> new ApiException(status, "BAD_RESPONSE", "Phản hồi từ máy chủ không hợp lệ");
        };
    }

    private static String base(long projectId) {
        return Paths.of(ApiPaths.BUGS, projectId);
    }
}
