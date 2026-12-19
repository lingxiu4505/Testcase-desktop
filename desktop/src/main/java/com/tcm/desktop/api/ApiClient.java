package com.tcm.desktop.api;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.tcm.common.api.ApiError;
import com.tcm.desktop.AppConfig;
import com.tcm.desktop.session.Session;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;

/**
 * HTTP client dung chung. Moi feature co 1 lop *Api rieng goi qua day.
 * Goi tu JavaFX: boc trong FxAsync.run(...) de khong treo giao dien.
 */
public final class ApiClient {

    public static final ObjectMapper JSON = new ObjectMapper()
            .registerModule(new JavaTimeModule())
            .disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS)
            .disable(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES);

    private static final HttpClient HTTP = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(5))
            .build();

    private ApiClient() {
    }

    public static <T> T get(String path, TypeReference<T> type) {
        return send(builder(path).GET().build(), type);
    }

    public static <T> T post(String path, Object body, TypeReference<T> type) {
        return send(builder(path).POST(jsonBody(body)).header("Content-Type", "application/json").build(), type);
    }

    public static <T> T put(String path, Object body, TypeReference<T> type) {
        return send(builder(path).PUT(jsonBody(body)).header("Content-Type", "application/json").build(), type);
    }

    /** PATCH khong body (tham so dat tren query string, vd. ?value=DONE). */
    public static <T> T patch(String path, TypeReference<T> type) {
        return send(builder(path).method("PATCH", HttpRequest.BodyPublishers.noBody()).build(), type);
    }

    public static void delete(String path) {
        send(builder(path).DELETE().build(), null);
    }

    private static HttpRequest.Builder builder(String path) {
        // AI co the cham -> timeout dai hon timeout goi AI cua backend (tcm.ai.timeout-seconds = 180)
        HttpRequest.Builder b = HttpRequest.newBuilder(URI.create(AppConfig.backendUrl() + path))
                .timeout(Duration.ofSeconds(path.contains("/ai/") ? 200 : 15))
                .header("Accept", "application/json");
        if (Session.token() != null) {
            b.header("Authorization", "Bearer " + Session.token());
        }
        return b;
    }

    private static HttpRequest.BodyPublisher jsonBody(Object body) {
        try {
            return HttpRequest.BodyPublishers.ofString(JSON.writeValueAsString(body));
        } catch (IOException e) {
            throw new IllegalArgumentException(e);
        }
    }

    private static <T> T send(HttpRequest req, TypeReference<T> type) {
        HttpResponse<String> res;
        try {
            res = HTTP.send(req, HttpResponse.BodyHandlers.ofString());
        } catch (IOException e) {
            throw ApiException.network();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw ApiException.network();
        }
        if (res.statusCode() >= 400) {
            throw toApiException(res);
        }
        try {
            if (type == null || res.body() == null || res.body().isBlank()) {
                return null;
            }
            return JSON.readValue(res.body(), type);
        } catch (IOException e) {
            throw new ApiException(res.statusCode(), "BAD_RESPONSE", "Phản hồi từ máy chủ không hợp lệ");
        }
    }

    /** Uu tien thong bao ApiError cua backend (vd. sai mat khau cung la 401); body rong -> thong bao mac dinh. */
    private static ApiException toApiException(HttpResponse<String> res) {
        String body = res.body();
        if (body != null && !body.isBlank()) {
            try {
                return ApiException.from(JSON.readValue(body, ApiError.class));
            } catch (IOException ignored) {
                // khong phai ApiError -> dung thong bao mac dinh ben duoi
            }
        }
        return switch (res.statusCode()) {
            case 401 -> new ApiException(401, "UNAUTHORIZED", "Phiên đăng nhập đã hết hạn, vui lòng đăng nhập lại");
            case 403 -> new ApiException(403, "FORBIDDEN", "Bạn không có quyền thực hiện thao tác này");
            default -> new ApiException(res.statusCode(), "BAD_RESPONSE", "Phản hồi từ máy chủ không hợp lệ");
        };
    }
}
