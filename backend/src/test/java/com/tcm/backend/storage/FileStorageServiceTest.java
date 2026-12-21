package com.tcm.backend.storage;

import com.tcm.backend.shared.BusinessException;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;

import java.nio.charset.StandardCharsets;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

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

    private static final long MB = 1024L * 1024;

    /** Dau tep MP4: 4 byte kich thuoc hop + "ftyp" + brand. */
    static byte[] mp4(String brand) {
        return ("\0\0\0 ftyp" + brand + "\0\0\0\0").getBytes(StandardCharsets.ISO_8859_1);
    }

    /** EBML header that cua WEBM: EBMLVersion, ReadVersion, MaxIDLength, MaxSizeLength, DocType "webm"... */
    static final byte[] WEBM = ebml("webm");

    static byte[] ebml(String docType) {
        byte[] head = bytes(0x1A, 0x45, 0xDF, 0xA3, 0x9F, 0x42, 0x86, 0x81, 0x01, 0x42, 0xF7, 0x81, 0x01,
                0x42, 0xF2, 0x81, 0x04, 0x42, 0xF3, 0x81, 0x08, 0x42, 0x82, 0x80 | docType.length());
        byte[] tail = bytes(0x42, 0x87, 0x81, 0x04, 0x42, 0x85, 0x81, 0x02);
        byte[] name = docType.getBytes(StandardCharsets.US_ASCII);
        byte[] out = new byte[head.length + name.length + tail.length];
        System.arraycopy(head, 0, out, 0, head.length);
        System.arraycopy(name, 0, out, head.length, name.length);
        System.arraycopy(tail, 0, out, head.length + name.length, tail.length);
        return out;
    }

    @Test
    void nhanDienVideoMp4VaWebm() {
        for (String brand : new String[]{"isom", "iso2", "mp41", "mp42", "avc1", "dash", "M4V "}) {
            assertThat(FileStorageService.detectVideoType(mp4(brand))).as(brand).isEqualTo("video/mp4");
        }
        assertThat(FileStorageService.detectVideoType(WEBM)).isEqualTo("video/webm");
        assertThat(FileStorageService.detectType(mp4("isom"))).isEqualTo(new FileStorageService.MediaType("video/mp4", true));
        assertThat(FileStorageService.detectType(WEBM).video()).isTrue();
        // anh van nhan nhu cu, khong bi coi la video
        assertThat(FileStorageService.detectType(bytes(0xFF, 0xD8, 0xFF, 0xE0)))
                .isEqualTo(new FileStorageService.MediaType("image/jpeg", false));
    }

    @Test
    void tuChoiMovAmThanhVaTepGiaDuoiMp4() {
        assertThat(FileStorageService.detectType(mp4("qt  "))).as(".mov QuickTime").isNull();
        assertThat(FileStorageService.detectType(mp4("M4A "))).as("am thanh M4A").isNull();
        assertThat(FileStorageService.detectType(mp4("M4B "))).as("sach noi M4B").isNull();
        assertThat(FileStorageService.detectType("day la van ban doi duoi .mp4".getBytes(StandardCharsets.UTF_8))).isNull();
        // "ftyp" sai vi tri hoac tep cut cut
        assertThat(FileStorageService.detectType("ftypisom\0\0\0\0".getBytes(StandardCharsets.ISO_8859_1))).isNull();
        assertThat(FileStorageService.detectType("\0\0\0 ftyp".getBytes(StandardCharsets.ISO_8859_1))).isNull();
        assertThat(FileStorageService.detectType(bytes(0x1A, 0x45, 0xDF))).isNull();
        // Matroska .mkv cung dau EBML nhung DocType "matroska" -> khong phai WEBM
        assertThat(FileStorageService.detectType(ebml("matroska"))).as(".mkv").isNull();
        assertThat(FileStorageService.detectType(bytes(0x1A, 0x45, 0xDF, 0xA3, 0x9F, 0x42, 0x86, 0x81, 0x01))).isNull();
        assertThat(FileStorageService.detectType(null)).isNull();
    }

    @Test
    void gioiHanDungLuongTheoLoai() {
        var image = new FileStorageService.MediaType("image/png", false);
        var video = new FileStorageService.MediaType("video/mp4", true);
        FileStorageService.checkSize(image, 20 * MB);
        FileStorageService.checkSize(video, 100 * MB);
        // anh 25MB bi chan du multipart cho phep toi 100MB
        assertThatThrownBy(() -> FileStorageService.checkSize(image, 25 * MB))
                .isInstanceOfSatisfying(BusinessException.class, e -> {
                    assertThat(e.getStatus()).isEqualTo(HttpStatus.PAYLOAD_TOO_LARGE);
                    assertThat(e.getCode()).isEqualTo("FILE_TOO_LARGE");
                    assertThat(e.getMessage()).isEqualTo("Ảnh vượt quá 20MB (tệp của bạn: 25MB)");
                });
        assertThatThrownBy(() -> FileStorageService.checkSize(video, 135 * MB))
                .hasMessage("Video vượt quá 100MB (tệp của bạn: 135MB)");
        // vuot 1 byte: khong hien "20MB > 20MB"
        assertThatThrownBy(() -> FileStorageService.checkSize(image, 20 * MB + 1))
                .hasMessage("Ảnh vượt quá 20MB (tệp của bạn: 20.1MB)");
    }

    @Test
    void dinhDangMegabyte() {
        assertThat(FileStorageService.megabytes(0)).isEqualTo("0");
        assertThat(FileStorageService.megabytes(MB)).isEqualTo("1");
        assertThat(FileStorageService.megabytes(MB + MB / 2)).isEqualTo("1.5");
        assertThat(FileStorageService.megabytes(135 * MB)).isEqualTo("135");
    }
}
