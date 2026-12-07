package com.tcm.desktop.api;

import com.tcm.common.api.ApiError;

/** Loi tu backend hoac loi mang - controller bat va hien Alerts.error(...) (NFR07). */
public class ApiException extends RuntimeException {

    private final int status;
    private final String code;

    public ApiException(int status, String code, String message) {
        super(message);
        this.status = status;
        this.code = code;
    }

    public static ApiException from(ApiError err) {
        return new ApiException(err.status(), err.code(), err.message());
    }

    public static ApiException network() {
        return new ApiException(0, "NETWORK_ERROR", "Khong ket noi duoc may chu. Kiem tra mang hoac backend.");
    }

    public int status() {
        return status;
    }

    public String code() {
        return code;
    }
}
