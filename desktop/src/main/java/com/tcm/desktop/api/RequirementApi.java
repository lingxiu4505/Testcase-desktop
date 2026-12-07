package com.tcm.desktop.api;

import com.fasterxml.jackson.core.type.TypeReference;
import com.tcm.common.api.ApiError;
import com.tcm.common.api.ApiPaths;
import com.tcm.common.dto.ModuleDto;
import com.tcm.common.dto.RequirementDto;
import com.tcm.common.dto.RequirementImportRequest;
import com.tcm.common.enums.RequirementSource;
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
import java.util.UUID;

/** TV2 - Goi REST cho Quan ly yeu cau (SRS 3.3). Goi tu UI phai boc trong FxAsync.run(...). */
public final class RequirementApi {

    /** Ket qua /extract (khop ParsedDocument cua backend). */
    public record ExtractedDocument(String fileName, RequirementSource source, String text) {
    }

    private static final HttpClient UPLOAD_HTTP = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(5))
            .build();

    private RequirementApi() {
    }

    public static List<RequirementDto> list(long projectId, Long moduleId) {
        String path = base(projectId) + (moduleId == null ? "" : "?moduleId=" + moduleId);
        return ApiClient.get(path, new TypeReference<>() { });
    }

    public static RequirementDto create(long projectId, RequirementDto dto) {
        return ApiClient.post(base(projectId), dto, new TypeReference<>() { });
    }

    public static RequirementDto update(long projectId, long id, RequirementDto dto) {
        return ApiClient.put(base(projectId) + "/" + id, dto, new TypeReference<>() { });
    }

    public static void delete(long projectId, long id) {
        ApiClient.delete(base(projectId) + "/" + id);
    }

    public static List<RequirementDto> importAll(long projectId, RequirementImportRequest request) {
        return ApiClient.post(base(projectId) + "/import", request, new TypeReference<>() { });
    }

    /**
     * Module cua du an de loc / gan yeu cau.
     * Tam dat o day vi ProjectApi (TV1) chua co ham nay - nen chuyen sang ProjectApi khi TV1 bo sung.
     */
    public static List<ModuleDto> modules(long projectId) {
        return ApiClient.get(Paths.of(ApiPaths.MODULES, projectId), new TypeReference<>() { });
    }

    /**
     * Upload tep (.docx/.pdf/.txt) len /extract de lay text xem truoc.
     * ApiClient chua ho tro multipart nen tu gui o day (cung URL goc, JWT va cach doc loi).
     */
    public static ExtractedDocument extract(long projectId, Path file) {
        String boundary = "----tcm" + UUID.randomUUID().toString().replace("-", "");
        byte[] body;
        try {
            body = multipartBody(boundary, file.getFileName().toString(), Files.readAllBytes(file));
        } catch (IOException e) {
            throw new ApiException(0, "FILE_READ_ERROR", "Khong doc duoc tep: " + file.getFileName());
        }
        HttpRequest.Builder b = HttpRequest.newBuilder(URI.create(AppConfig.backendUrl() + base(projectId) + "/extract"))
                .timeout(Duration.ofSeconds(60))
                .header("Accept", "application/json")
                .header("Content-Type", "multipart/form-data; boundary=" + boundary)
                .POST(HttpRequest.BodyPublishers.ofByteArray(body));
        if (Session.token() != null) {
            b.header("Authorization", "Bearer " + Session.token());
        }
        return send(b.build());
    }

    static byte[] multipartBody(String boundary, String fileName, byte[] content) {
        try (ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            String safeName = fileName.replace("\"", "_");
            String header = "--" + boundary + "\r\n"
                    + "Content-Disposition: form-data; name=\"file\"; filename=\"" + safeName + "\"; filename*=UTF-8''"
                    + URLEncoder.encode(fileName, StandardCharsets.UTF_8).replace("+", "%20") + "\r\n"
                    + "Content-Type: application/octet-stream\r\n\r\n";
            out.write(header.getBytes(StandardCharsets.UTF_8));
            out.write(content);
            out.write(("\r\n--" + boundary + "--\r\n").getBytes(StandardCharsets.UTF_8));
            return out.toByteArray();
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private static ExtractedDocument send(HttpRequest req) {
        HttpResponse<String> res;
        try {
            res = UPLOAD_HTTP.send(req, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
        } catch (IOException e) {
            throw ApiException.network();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw ApiException.network();
        }
        try {
            if (res.statusCode() == 401) {
                throw new ApiException(401, "UNAUTHORIZED", "Phien dang nhap da het han");
            }
            if (res.statusCode() == 413) {
                throw new ApiException(413, "FILE_TOO_LARGE", "Tep qua lon (toi da 20MB)");
            }
            if (res.statusCode() >= 400) {
                throw ApiException.from(ApiClient.JSON.readValue(res.body(), ApiError.class));
            }
            return ApiClient.JSON.readValue(res.body(), ExtractedDocument.class);
        } catch (IOException e) {
            throw new ApiException(res.statusCode(), "BAD_RESPONSE", "Phan hoi tu may chu khong hop le");
        }
    }

    private static String base(long projectId) {
        return Paths.of(ApiPaths.REQUIREMENTS, projectId);
    }
}
