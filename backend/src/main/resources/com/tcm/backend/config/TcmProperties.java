package com.tcm.backend.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "tcm")
public record TcmProperties(Security security, Storage storage, Ai ai) {

    public record Security(String jwtSecret, long jwtExpirationMinutes) {
    }

    public record Storage(String rootDir) {
    }

    public record Ai(String provider, int timeoutSeconds, ProviderConfig gemini, ProviderConfig openai) {
    }

    /** API key chi nam o backend (bien moi truong), khong bao gio gui xuong desktop (NFR03). */
    public record ProviderConfig(String apiKey, String model, String baseUrl) {
    }
}
