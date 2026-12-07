package com.tcm.desktop.api;

import com.fasterxml.jackson.core.type.TypeReference;
import com.tcm.common.api.ApiPaths;
import com.tcm.common.dto.DashboardDto;

public final class DashboardApi {
    private DashboardApi() {
    }

    public static DashboardDto get(long projectId) {
        return ApiClient.get(Paths.of(ApiPaths.REPORTS, projectId) + "/dashboard", new TypeReference<>() { });
    }
}
