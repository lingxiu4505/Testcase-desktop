package com.tcm.backend.storage;

import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;

import static org.assertj.core.api.Assertions.assertThat;

class FileStorageServiceTest {

    private static byte[] bytes(int... v) {
        byte[] b = new byte[v.length];
        for (int i = 0; i < v.length; i++) {
            b[i] = (byte) v[i];
        }
        return b;
    }

    @Test
    void nhanDienDungAnhThat() {
        assertThat(FileStorageService.detectImageType(bytes(0x89, 'P', 'N', 'G', 0x0D, 0x0A, 0x1A, 0x0A, 0, 0, 0, 0x0D)))
                .isEqualTo("image/png");
        assertThat(FileStorageService.detectImageType(bytes(0xFF, 0xD8, 0xFF, 0xE0))).isEqualTo("image/jpeg");
        assertThat(FileStorageService.detectImageType("GIF89a".getBytes(StandardCharsets.US_ASCII))).isEqualTo("image/gif");
        assertThat(FileStorageService.detectImageType("RIFF\0\0\0\0WEBP".getBytes(StandardCharsets.US_ASCII)))
                .isEqualTo("image/webp");
    }

    @Test
    void tuChoiTepGiaMaoAnh() {
        // tep doi duoi thanh .png: zip, exe, van ban, rong, qua ngan
        assertThat(FileStorageService.detectImageType(bytes('P', 'K', 3, 4))).isNull();
        assertThat(FileStorageService.detectImageType(bytes('M', 'Z', 0x90, 0))).isNull();
        assertThat(FileStorageService.detectImageType("xin chao".getBytes(StandardCharsets.UTF_8))).isNull();
        assertThat(FileStorageService.detectImageType(new byte[0])).isNull();
        assertThat(FileStorageService.detectImageType(bytes(1, 2, 3))).isNull();
        assertThat(FileStorageService.detectImageType(bytes(0x89, 'P', 'N'))).isNull();
        assertThat(FileStorageService.detectImageType("RIFF\0\0\0\0WAVE".getBytes(StandardCharsets.US_ASCII))).isNull();
        assertThat(FileStorageService.detectImageType(null)).isNull();
    }
}
