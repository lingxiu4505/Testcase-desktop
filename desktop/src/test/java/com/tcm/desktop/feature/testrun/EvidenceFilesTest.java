package com.tcm.desktop.feature.testrun;

import com.tcm.common.dto.AttachmentDto;
import com.tcm.common.enums.Role;
import com.tcm.common.enums.TestRunStatus;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Logic thuan cua minh chung anh / video (khong can JavaFX). */
class EvidenceFilesTest {

    private static final long MB = 1024L * 1024;

    @Test
    void nhanLoaiTheoDuoiTep() {
        assertEquals(EvidenceFiles.Kind.IMAGE, EvidenceFiles.kindOfName("a.PNG"));
        assertEquals(EvidenceFiles.Kind.IMAGE, EvidenceFiles.kindOfName("a.webp"));
        assertEquals(EvidenceFiles.Kind.VIDEO, EvidenceFiles.kindOfName("quay man hinh.MP4"));
        assertEquals(EvidenceFiles.Kind.VIDEO, EvidenceFiles.kindOfName("a.webm"));
        assertNull(EvidenceFiles.kindOfName("a.mov"));
        assertNull(EvidenceFiles.kindOfName("bao-cao.pdf"));
        assertNull(EvidenceFiles.kindOfName(null));
    }

    @Test
    void nhanLoaiTheoContentTypeBackend() {
        assertEquals(EvidenceFiles.Kind.VIDEO, EvidenceFiles.kindOf(new AttachmentDto(1L, "a.bin", "video/mp4", 1)));
        assertEquals(EvidenceFiles.Kind.VIDEO, EvidenceFiles.kindOf(new AttachmentDto(1L, "a", "VIDEO/WEBM", 1)));
        // ten tep la .mp4 nhung backend nhan dang la anh -> theo backend
        assertEquals(EvidenceFiles.Kind.IMAGE, EvidenceFiles.kindOf(new AttachmentDto(1L, "a.mp4", "image/png", 1)));
        assertEquals(EvidenceFiles.Kind.IMAGE, EvidenceFiles.kindOf(new AttachmentDto(1L, "a", null, 1)));
        assertEquals(EvidenceFiles.VIDEO_GLYPH, EvidenceFiles.glyph(EvidenceFiles.Kind.VIDEO));
        assertEquals(EvidenceFiles.IMAGE_GLYPH, EvidenceFiles.glyph(EvidenceFiles.Kind.IMAGE));
    }

    @Test
    void kiemTraTruocKhiTaiLen() {
        assertNull(EvidenceFiles.validate("a.png", 20 * MB));
        assertNull(EvidenceFiles.validate("a.mp4", 100 * MB));
        assertNull(EvidenceFiles.validate("a.mp4", null));
        assertEquals("'a.png': ảnh vượt quá 20MB (tệp của bạn: 25 MB)", EvidenceFiles.validate("a.png", 25 * MB));
        assertEquals("'a.mp4': video vượt quá 100MB (tệp của bạn: 135 MB)", EvidenceFiles.validate("a.mp4", 135 * MB));
        assertTrue(EvidenceFiles.validate("quay.mov", 1L).contains("không được hỗ trợ"));
    }

    @Test
    void dinhDangDungLuong() {
        assertEquals("0 B", EvidenceFiles.formatSize(0));
        assertEquals("512 B", EvidenceFiles.formatSize(512));
        assertEquals("1,5 KB", EvidenceFiles.formatSize(1536));
        assertEquals("1 MB", EvidenceFiles.formatSize(MB));
        assertEquals("20,1 MB", EvidenceFiles.formatSize(20 * MB + 1));
        assertEquals("135 MB", EvidenceFiles.formatSize(135 * MB));
    }

    @Test
    void nhanVaTomTat() {
        AttachmentDto video = new AttachmentDto(5L, "loi.mp4", "video/mp4", 3 * MB / 2);
        AttachmentDto image = new AttachmentDto(6L, "anh.png", "image/png", 2048);
        assertEquals("loi.mp4 (1,5 MB)", EvidenceFiles.label(video));
        assertEquals("Minh chứng #7", EvidenceFiles.label(new AttachmentDto(7L, " ", "image/png", 0)));
        assertEquals("Chưa có minh chứng", EvidenceFiles.summary(List.of()));
        assertEquals("1 ảnh, 1 video", EvidenceFiles.summary(List.of(video, image)));
        assertEquals("1 video", EvidenceFiles.summary(List.of(video)));
    }

    @Test
    void danhSachTuDto_tuongThichBackendCu() {
        AttachmentDto a = new AttachmentDto(5L, "loi.mp4", "video/mp4", 10);
        assertEquals(List.of(a), EvidenceFiles.of(List.of(a), List.of(5L)));
        // backend cu chi tra attachmentIds
        List<AttachmentDto> legacy = EvidenceFiles.of(null, List.of(3L));
        assertEquals(1, legacy.size());
        assertEquals(EvidenceFiles.Kind.IMAGE, EvidenceFiles.kindOf(legacy.get(0)));
        assertEquals(List.of(), EvidenceFiles.of(List.of(), null));
    }

    @Test
    void duoiTepTam() {
        assertEquals(".mp4", EvidenceFiles.tempSuffix(new AttachmentDto(1L, "x", "video/mp4", 1)));
        assertEquals(".webm", EvidenceFiles.tempSuffix(new AttachmentDto(1L, "x.mp4", "video/webm", 1)));
        assertEquals(".png", EvidenceFiles.tempSuffix(new AttachmentDto(1L, "a.PNG", "image/png", 1)));
        assertEquals(".bin", EvidenceFiles.tempSuffix(new AttachmentDto(1L, "khong-duoi", "image/png", 1)));
    }

    @Test
    void lyDoKhoaNutThemMinhChungTestRun() {
        assertEquals("Admin chỉ được xem minh chứng",
                EvidenceFiles.testRunLockReason(Role.ADMIN, false, TestRunStatus.IN_PROGRESS, true));
        assertTrue(EvidenceFiles.testRunLockReason(Role.DEVELOPER, false, TestRunStatus.IN_PROGRESS, true)
                .startsWith("Chỉ Tester"));
        assertTrue(EvidenceFiles.testRunLockReason(Role.TESTER, true, TestRunStatus.COMPLETED, true)
                .contains("đã hoàn thành"));
        assertTrue(EvidenceFiles.testRunLockReason(Role.TESTER, true, TestRunStatus.IN_PROGRESS, false)
                .startsWith("Thực thi Test Case"));
        assertNull(EvidenceFiles.testRunLockReason(Role.TESTER, true, TestRunStatus.IN_PROGRESS, true));
        assertNull(EvidenceFiles.testRunLockReason(Role.PROJECT_MANAGER, true, TestRunStatus.PLANNED, true));
    }
}
