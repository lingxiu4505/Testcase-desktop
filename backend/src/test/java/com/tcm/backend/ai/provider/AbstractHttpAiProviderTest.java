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

/** Tu thu lai khi AI qua tai (5xx, trong ngan sach thoi gian) va thong bao loi than thien. */
class AbstractHttpAiProviderTest {

    private final List<Duration> waits = new ArrayList<>();
    /** Dong ho gia: chi tang khi "cho" hoac khi test tu cong them. */
    private long clock;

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
            clock += delay.toMillis();
        }

        @Override
        protected long nowMillis() {
            return clock;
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
    void loi429_khongThuLai_baoVuotGioiHan() {
        AtomicInteger calls = new AtomicInteger();
        assertThatThrownBy(() -> provider.call(() -> {
            calls.incrementAndGet();
            throw HttpClientErrorException.create(HttpStatus.TOO_MANY_REQUESTS, "quota", null, null, null);
        })).isInstanceOf(AiException.class).hasMessageContaining("giới hạn");
        assertThat(calls).hasValue(1);
        assertThat(waits).isEmpty();
    }

    @Test
    void loi503Cham_vuotNganSachThoiGian_khongThuLaiNua() {
        AtomicInteger calls = new AtomicInteger();
        assertThatThrownBy(() -> provider.call(() -> {
            calls.incrementAndGet();
            clock += 19_000;   // moi lan goi mat 19s roi moi tra 503
            throw HttpServerErrorException.create(HttpStatus.SERVICE_UNAVAILABLE, "overloaded", null, null, null);
        })).isInstanceOf(AiException.class).hasMessageContaining("quá tải");
        // 19s + cho 2s > ngan sach 20s -> khong goi lai, request khong keo dai qua thoi gian cho cua desktop
        assertThat(calls).hasValue(1);
        assertThat(waits).isEmpty();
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
