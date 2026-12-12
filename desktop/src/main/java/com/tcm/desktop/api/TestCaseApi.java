package com.tcm.desktop.api;

import com.fasterxml.jackson.core.type.TypeReference;
import com.tcm.common.api.ApiError;
import com.tcm.common.api.ApiPaths;
import com.tcm.common.dto.TestCaseAssignRequest;
import com.tcm.common.dto.TestCaseDto;
import com.tcm.common.dto.TestResultDto;
import com.tcm.common.enums.Priority;
import com.tcm.common.enums.TestStatus;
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
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * TV3 - Goi REST Test Case (SRS 3.5). Goi tu UI phai boc trong FxAsync.run(...).
 * Kem cac ham HTTP dung chung cho TV3 ma ApiClient chua ho tro: tai file nhi phan, upload multipart.
 */
public final class TestCaseApi {

    /** Bo loc danh sach / export (khop tham so cua backend). null / false = khong loc. */
    public record Filter(String keyword, Long moduleId, Long requirementId, Priority priority, TestStatus status,
                         Long assigneeId, boolean unassigned) {

        public static Filter none() {
            return new Filter(null, null, null, null, null, null, false);
        }

        /** "?keyword=...&moduleId=..." hoac "" neu khong loc gi. */
        public String toQueryString() {
            List<String> params = new ArrayList<>();
            if (keyword != null && !keyword.isBlank()) {
                params.add("keyword=" + URLEncoder.encode(keyword.strip(), StandardCharsets.UTF_8));
            }
            add(params, "moduleId", moduleId);
            add(params, "requirementId", requirementId);
            add(params, "priority", priority == null ? null : priority.name());
            add(params, "status", status == null ? null : status.name());
            if (unassigned) {
                params.add("unassigned=true");
            } else {
                add(params, "assigneeId", assigneeId);
            }
            return params.isEmpty() ? "" : "?" + String.join("&", params);
        }

        private static void add(List<String> params, String name, Object value) {
            if (value != null) {
                params.add(name + "=" + value);
            }
        }
    }

    static final String XLSX = "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet";

    private static final HttpClient HTTP = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(5))
            .build();

    private TestCaseApi() {
    }

    public static List<TestCaseDto> list(long projectId, Filter filter) {
        return ApiClient.get(base(projectId) + (filter == null ? "" : filter.toQueryString()), new TypeReference<>() { });
    }

    public static TestCaseDto get(long projectId, long id) {
        return ApiClient.get(base(projectId) + "/" + id, new TypeReference<>() { });
    }

    public static TestCaseDto create(long projectId, TestCaseDto dto) {
        return ApiClient.post(base(projectId), dto, new TypeReference<>() { });
    }

    public static TestCaseDto update(long projectId, long id, TestCaseDto dto) {
        return ApiClient.put(base(projectId) + "/" + id, dto, new TypeReference<>() { });
    }

    public static void delete(long projectId, long id) {
        ApiClient.delete(base(projectId) + "/" + id);
    }

    /** assigneeId null = bo phan cong. */
    public static List<TestCaseDto> assign(long projectId, List<Long> testCaseIds, Long assigneeId) {
        return send(request(base(projectId) + "/assign", Duration.ofSeconds(15))
                        .method("PATCH", HttpRequest.BodyPublishers.ofString(json(
                                new TestCaseAssignRequest(testCaseIds, assigneeId)), StandardCharsets.UTF_8))
                        .header("Content-Type", "application/json").build(),
                new TypeReference<>() { });
    }

    /** Tester tu nhan cac Test Case chua ai phu trach. */
    public static List<TestCaseDto> claim(long projectId, List<Long> testCaseIds) {
        return patchIds(base(projectId) + "/claim", testCaseIds);
    }

    /** Tester tra lai cac Test Case minh dang phu trach. */
    public static List<TestCaseDto> release(long projectId, List<Long> testCaseIds) {
        return patchIds(base(projectId) + "/release", testCaseIds);
    }

    private static List<TestCaseDto> patchIds(String path, List<Long> testCaseIds) {
        return send(request(path, Duration.ofSeconds(15))
                        .method("PATCH", HttpRequest.BodyPublishers.ofString(json(testCaseIds), StandardCharsets.UTF_8))
                        .header("Content-Type", "application/json").build(),
                new TypeReference<>() { });
    }

    /** Lich su thuc thi cua Test Case qua cac dot (moi nhat truoc). */
    public static List<TestResultDto> history(long projectId, long testCaseId) {
        return ApiClient.get(base(projectId) + "/" + testCaseId + "/history", new TypeReference<>() { });
    }

    /** Tai file Excel theo bo loc hien tai. */
    public static byte[] exportExcel(long projectId, Filter filter) {
        return downloadBytes(base(projectId) + "/export" + (filter == null ? "" : filter.toQueryString()));
    }

    /** Import tat ca hoac khong; file co dong loi -> ApiException kem danh sach loi tung dong. */
    public static List<TestCaseDto> importExcel(long projectId, Path file) {
        return uploadFile(base(projectId) + "/import", file, XLSX, new TypeReference<>() { });
    }

    // ------------------------------------------------------------------ HTTP dung chung TV3

    /** GET tra ve noi dung nhi phan (Excel, anh). */
    static byte[] downloadBytes(String path) {
        HttpRequest req = request(path, Duration.ofSeconds(60)).header("Accept", "*/*").GET().build();
        HttpResponse<byte[]> res;
        try {
            res = HTTP.send(req, HttpResponse.BodyHandlers.ofByteArray());
        } catch (IOException e) {
            throw ApiException.network();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw ApiException.network();
        }
        if (res.statusCode() >= 400) {
            throw error(res.statusCode(), new String(res.body(), StandardCharsets.UTF_8));
        }
        return res.body();
    }

    /** POST multipart 1 tep (part "file"), path co the kem query string. */
    static <T> T uploadFile(String path, Path file, String contentType, TypeReference<T> type) {
        byte[] content;
        try {
            content = Files.readAllBytes(file);
        } catch (IOException e) {
            throw new ApiException(0, "FILE_READ_ERROR", "Không đọc được tệp: " + file.getFileName());
        }
        String boundary = "----tcm" + UUID.randomUUID().toString().replace("-", "");
        HttpRequest req = request(path, Duration.ofSeconds(60))
                .header("Content-Type", "multipart/form-data; boundary=" + boundary)
                .POST(HttpRequest.BodyPublishers.ofByteArray(
                        multipartBody(boundary, file.getFileName().toString(), contentType, content)))
                .build();
        return send(req, type);
    }

    static byte[] multipartBody(String boundary, String fileName, String contentType, byte[] content) {
        try (ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            String safeName = fileName.replace("\"", "_").replace("\r", "_").replace("\n", "_");
            String header = "--" + boundary + "\r\n"
                    + "Content-Disposition: form-data; name=\"file\"; filename=\"" + safeName + "\"; filename*=UTF-8''"
                    + URLEncoder.encode(fileName, StandardCharsets.UTF_8).replace("+", "%20") + "\r\n"
                    + "Content-Type: " + contentType + "\r\n\r\n";
            out.write(header.getBytes(StandardCharsets.UTF_8));
            out.write(content);
            out.write(("\r\n--" + boundary + "--\r\n").getBytes(StandardCharsets.UTF_8));
            return out.toByteArray();
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    static HttpRequest.Builder request(String path, Duration timeout) {
        HttpRequest.Builder b = HttpRequest.newBuilder(URI.create(AppConfig.backendUrl() + path))
                .timeout(timeout)
                .header("Accept", "application/json");
        if (Session.token() != null) {
            b.header("Authorization", "Bearer " + Session.token());
        }
        return b;
    }

    static <T> T send(HttpRequest req, TypeReference<T> type) {
        HttpResponse<String> res;
        try {
            res = HTTP.send(req, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
        } catch (IOException e) {
            throw ApiException.network();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw ApiException.network();
        }
        if (res.statusCode() >= 400) {
            throw error(res.statusCode(), res.body());
        }
        try {
            return res.body() == null || res.body().isBlank() ? null : ApiClient.JSON.readValue(res.body(), type);
        } catch (IOException e) {
            throw new ApiException(res.statusCode(), "BAD_RESPONSE", "Phản hồi từ máy chủ không hợp lệ");
        }
    }

    /** Uu tien ApiError cua backend (kem chi tiet tung dong loi); khong co thi thong bao theo ma HTTP. */
    static ApiException error(int status, String body) {
        if (body != null && !body.isBlank()) {
            try {
                return ApiException.from(ApiClient.JSON.readValue(body, ApiError.class));
            } catch (IOException ignored) {
                // khong phai ApiError
            }
        }
        return switch (status) {
            case 401 -> new ApiException(401, "UNAUTHORIZED", "Phiên đăng nhập đã hết hạn, vui lòng đăng nhập lại");
            case 403 -> new ApiException(403, "FORBIDDEN", "Bạn không có quyền thực hiện thao tác này");
            case 413 -> new ApiException(413, "FILE_TOO_LARGE", "Tệp quá lớn (tối đa 20MB)");
            default -> new ApiException(status, "BAD_RESPONSE", "Phản hồi từ máy chủ không hợp lệ");
        };
    }

    private static String json(Object body) {
        try {
            return ApiClient.JSON.writeValueAsString(body);
        } catch (IOException e) {
            throw new IllegalArgumentException(e);
        }
    }

    private static String base(long projectId) {
        return Paths.of(ApiPaths.TEST_CASES, projectId);
    }
}
