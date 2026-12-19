package com.tcm.backend.ai.provider;

import com.tcm.backend.ai.AiException;
import com.tcm.backend.ai.AiProvider;
import com.tcm.backend.config.TcmProperties;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;

import java.time.Duration;
import java.util.List;
import java.util.Set;
import java.util.function.Supplier;

abstract class AbstractHttpAiProvider implements AiProvider {

    private static final Logger log = LoggerFactory.getLogger(AbstractHttpAiProvider.class);

    /**
     * Loi tam thoi phia nha cung cap AI (qua tai) -> tu thu lai. Khong thu lai 429: het quota
     * theo phut/ngay thi cho vai giay khong giup duoc, chi ton them luot goi.
     */
    static final Set<Integer> RETRYABLE = Set.of(500, 502, 503, 504);
    /** Cho truoc moi lan thu lai; toi da 3 lan goi. */
    static final List<Duration> RETRY_DELAYS = List.of(Duration.ofSeconds(2), Duration.ofSeconds(5));
    /**
     * Chi thu lai khi tong thoi gian tu lan goi dau (tinh ca lan cho) con trong ngan sach nay,
     * de ca request van xong truoc khi desktop het cho (90s cho duong dan /ai/).
     */
    static final Duration RETRY_BUDGET = Duration.ofSeconds(20);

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
        long start = nowMillis();
        for (int attempt = 0; ; attempt++) {
            try {
                return request.get();
            } catch (ResourceAccessException e) {
                throw AiException.network(e);
            } catch (RestClientResponseException e) {
                int status = e.getStatusCode().value();
                Duration delay = attempt < RETRY_DELAYS.size() ? RETRY_DELAYS.get(attempt) : null;
                boolean withinBudget = delay != null
                        && nowMillis() - start + delay.toMillis() <= RETRY_BUDGET.toMillis();
                if (!RETRYABLE.contains(status) || !withinBudget) {
                    throw AiException.api(status, e.getResponseBodyAsString(), model());
                }
                // khong log body/key: chi ma loi va lan thu
                log.warn("AI '{}' tra ve {} - thu lai lan {} sau {} giay", name(), status, attempt + 1,
                        delay.toSeconds());
                sleep(delay);
            }
        }
    }

    /** Tach rieng de unit test khong phai cho that. */
    protected void sleep(Duration delay) {
        try {
            Thread.sleep(delay.toMillis());
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new AiException("AI_INTERRUPTED", "Yêu cầu sinh Test Case đã bị hủy, vui lòng thử lại");
        }
    }

    /** Tach rieng de unit test gia lap thoi gian troi qua. */
    protected long nowMillis() {
        return System.currentTimeMillis();
    }
}
