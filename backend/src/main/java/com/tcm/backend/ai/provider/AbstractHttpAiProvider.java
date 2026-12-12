package com.tcm.backend.ai.provider;

import com.tcm.backend.ai.AiException;
import com.tcm.backend.ai.AiProvider;
import com.tcm.backend.config.TcmProperties;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;

import java.util.function.Supplier;

abstract class AbstractHttpAiProvider implements AiProvider {

    protected final TcmProperties.ProviderConfig config;
    protected final RestClient http;

    protected AbstractHttpAiProvider(TcmProperties.ProviderConfig config, int timeoutSeconds) {
        this.config = config;
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(10_000);
        factory.setReadTimeout(timeoutSeconds * 1000);
        this.http = RestClient.builder().baseUrl(config.baseUrl()).requestFactory(factory).build();
    }

    @Override
    public String model() {
        return config.model();
    }

    protected <T> T call(Supplier<T> request) {
        // Kiem tra luc goi (khong phai luc khoi dong) de cac thanh vien khong lam AI van chay duoc backend
        if (config.apiKey() == null || config.apiKey().isBlank()) {
            throw new AiException("AI_NOT_CONFIGURED",
                    "Chưa cấu hình API key cho '" + name() + "' (GEMINI_API_KEY / OPENAI_API_KEY)");
        }
        try {
            return request.get();
        } catch (ResourceAccessException e) {
            throw AiException.network(e);
        } catch (RestClientResponseException e) {
            throw AiException.api(e.getStatusCode().value(), e.getResponseBodyAsString());
        }
    }
}
