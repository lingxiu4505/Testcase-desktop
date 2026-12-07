package com.tcm.desktop.api;

import com.fasterxml.jackson.core.type.TypeReference;
import com.tcm.common.api.ApiPaths;
import com.tcm.common.dto.DashboardDto;
import com.tcm.desktop.AppConfig;
import com.tcm.desktop.session.Session;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;

/** TV4 - Dashboard va xuat bao cao (SRS 3.8). Goi tu UI phai boc trong FxAsync.run(...). */
public final class DashboardApi {

    private static final HttpClient RAW_HTTP = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(5))
            .build();

    private DashboardApi() {
    }

    public static DashboardDto get(long projectId) {
        return ApiClient.get(Paths.of(ApiPaths.REPORTS, projectId) + "/dashboard", new TypeReference<>() { });
    }

    /** Noi dung file bao cao kiem thu Excel (.xlsx). */
    public static byte[] exportReport(long projectId) {
        HttpRequest.Builder b = HttpRequest.newBuilder(
                        URI.create(AppConfig.backendUrl() + Paths.of(ApiPaths.REPORTS, projectId) + "/export"))
                .timeout(Duration.ofSeconds(60))
                .header("Accept", "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet, application/json")
                .GET();
        if (Session.token() != null) {
            b.header("Authorization", "Bearer " + Session.token());
        }
        HttpResponse<byte[]> res;
        try {
            res = RAW_HTTP.send(b.build(), HttpResponse.BodyHandlers.ofByteArray());
        } catch (IOException e) {
            throw ApiException.network();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw ApiException.network();
        }
        if (res.statusCode() >= 400) {
            throw BugApi.toApiException(res.statusCode(), res.body());
        }
        return res.body();
    }
}
