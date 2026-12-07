package com.tcm.desktop;

/** Cau hinh client. Desktop KHONG giu AI API key - moi loi goi AI di qua backend (NFR03). */
public final class AppConfig {
    private AppConfig() {
    }

    public static String backendUrl() {
        return System.getProperty("tcm.backend.url",
                System.getenv().getOrDefault("TCM_BACKEND_URL", "http://localhost:8080"));
    }
}
