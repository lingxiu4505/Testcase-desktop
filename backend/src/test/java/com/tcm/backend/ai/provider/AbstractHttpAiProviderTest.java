package com.tcm.backend.ai.provider;

import com.tcm.backend.ai.AiException;
import com.tcm.backend.config.TcmProperties;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.HttpServerErrorException;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** Tu thu lai khi AI qua tai (503/429/5xx) va thong bao loi than thien. */
class AbstractHttpAiProviderTest {

    private final List<Duration> waits = new ArrayList<>();

    private final AbstractHttpAiProvider provider = new AbstractHttpAiProvider(
            new TcmProperties.ProviderConfig("key", "gemini-test", "http://localhost"), 5) {
        @Override
        public String name() {
            return "test";
        }

        @Override
        public String complete(String prompt) {
            return null;
        }

        @Override
        protected void sleep(Duration delay) {
            waits.add(delay);   // khong cho that
        }
    };

    @Test
    void loi503_thuLaiRoiThanhCong() {
        AtomicInteger calls = new AtomicInteger();
        String result = provider.call(() -> {
            if (calls.incrementAndGet() < 3) {
                throw HttpServerErrorException.create(HttpStatus.SERVICE_UNAVAILABLE, "overloaded", null, null, null);
            }
            return "ok";
        });
        assertThat(result).isEqualTo("ok");
        assertThat(calls).hasValue(3);
        assertThat(waits).containsExactly(Duration.ofSeconds(2), Duration.ofSeconds(5));
    }

    @Test
    void loi503_hetLuotThuLai_baoQuaTai() {
        AtomicInteger calls = new AtomicInteger();
        assertThatThrownBy(() -> provider.call(() -> {
            calls.incrementAndGet();
            throw HttpServerErrorException.create(HttpStatus.SERVICE_UNAVAILABLE, "overloaded", null, null, null);
        }))
                .isInstanceOf(AiException.class)
                .hasMessageContaining("quá tải");
        assertThat(calls).hasValue(3);
    }

    @Test
    void loi429_cungThuLai() {
        AtomicInteger calls = new AtomicInteger();
        String result = provider.call(() -> {
            if (calls.incrementAndGet() == 1) {
                throw HttpClientErrorException.create(HttpStatus.TOO_MANY_REQUESTS, "quota", null, null, null);
            }
            return "ok";
        });
        assertThat(result).isEqualTo("ok");
        assertThat(waits).hasSize(1);
    }

    @Test
    void loi404Model_khongThuLai_baoKiemTraCauHinh() {
        AtomicInteger calls = new AtomicInteger();
        assertThatThrownBy(() -> provider.call(() -> {
            calls.incrementAndGet();
            throw HttpClientErrorException.create(HttpStatus.NOT_FOUND, "no model", null, null, null);
        }))
                .isInstanceOf(AiException.class)
                .hasMessageContaining("gemini-test")
                .hasMessageContaining("GEMINI_MODEL");
        assertThat(calls).hasValue(1);
        assertThat(waits).isEmpty();
    }

    @Test
    void loi401_baoApiKeyKhongHopLe() {
        assertThatThrownBy(() -> provider.call(() -> {
            throw HttpClientErrorException.create(HttpStatus.UNAUTHORIZED, "bad key", null, null, null);
        })).isInstanceOf(AiException.class).hasMessageContaining("API key");
        assertThat(waits).isEmpty();
    }
}
