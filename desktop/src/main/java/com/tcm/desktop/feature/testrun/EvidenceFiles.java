package com.tcm.desktop.feature.testrun;

import com.tcm.common.dto.AttachmentDto;
import com.tcm.common.enums.Role;
import com.tcm.common.enums.TestRunStatus;
import com.tcm.desktop.api.TestRunApi;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Logic thuan (khong JavaFX) cho minh chung anh / video cua Bug va ket qua Test Run:
 * nhan loai, nhan hien thi, dinh dang dung luong, kiem tra truoc khi tai len.
 * Backend van nhan dang lai bang noi dung tep - o day chi de bao loi som cho nguoi dung.
 */
public final class EvidenceFiles {

    public enum Kind { IMAGE, VIDEO }

    /** Bieu tuong Segoe MDL2 Assets (font co san tren Windows, xem util/Icons). */
    public static final String IMAGE_GLYPH = "";
    public static final String VIDEO_GLYPH = "";

    public static final List<String> IMAGE_PATTERNS = List.of("*.png", "*.jpg", "*.jpeg", "*.gif", "*.webp");
    public static final List<String> VIDEO_PATTERNS = List.of("*.mp4", "*.m4v", "*.webm");

    public static final String EMPTY_TEXT = "Chưa có minh chứng";
    public static final String UNSUPPORTED_HINT = "chỉ chấp nhận ảnh PNG/JPEG/GIF/WEBP hoặc video MP4/WEBM";

    private static final long KB = 1024;
    private static final long MB = 1024 * KB;

    private EvidenceFiles() {
    }

    /** Loai theo duoi tep; null = khong ho tro (vd. .mov, .pdf). */
    public static Kind kindOfName(String fileName) {
        String type = TestRunApi.evidenceContentType(fileName == null ? "" : fileName);
        if (type.startsWith("image/")) {
            return Kind.IMAGE;
        }
        return type.startsWith("video/") ? Kind.VIDEO : null;
    }

    /** Loai cua minh chung da luu (contentType do backend nhan dang). */
    public static Kind kindOf(AttachmentDto a) {
        return a != null && a.contentType() != null && a.contentType().toLowerCase(Locale.ROOT).startsWith("video/")
                ? Kind.VIDEO : Kind.IMAGE;
    }

    public static String glyph(Kind kind) {
        return kind == Kind.VIDEO ? VIDEO_GLYPH : IMAGE_GLYPH;
    }

    public static long maxBytes(Kind kind) {
        return kind == Kind.VIDEO ? AttachmentDto.MAX_VIDEO_BYTES : AttachmentDto.MAX_IMAGE_BYTES;
    }

    /**
     * Loi cua 1 tep truoc khi tai len (null = hop le).
     *
     * @param size dung luong tep; null = khong biet (bo qua kiem tra dung luong)
     */
    public static String validate(String fileName, Long size) {
        Kind kind = kindOfName(fileName);
        if (kind == null) {
            return "'" + fileName + "' không được hỗ trợ - " + UNSUPPORTED_HINT;
        }
        long max = maxBytes(kind);
        if (size != null && size > max) {
            return "'" + fileName + "': " + (kind == Kind.VIDEO ? "video" : "ảnh") + " vượt quá " + max / MB
                    + "MB (tệp của bạn: " + formatSize(size) + ")";
        }
        return null;
    }

    /** Dung luong de doc: 512 B, 1,5 KB, 12,3 MB (lam tron len de khong hien "20 MB" cho tep 20MB + 1 byte). */
    public static String formatSize(long bytes) {
        if (bytes < KB) {
            return bytes + " B";
        }
        long unit = bytes < MB ? KB : MB;
        long tenths = (bytes * 10 + unit - 1) / unit;
        String number = tenths % 10 == 0 ? String.valueOf(tenths / 10) : (tenths / 10) + "," + (tenths % 10);
        return number + (unit == KB ? " KB" : " MB");
    }

    /** Nhan trong danh sach: "loi-dang-nhap.mp4 (12,3 MB)". */
    public static String label(AttachmentDto a) {
        String name = a.fileName() == null || a.fileName().isBlank() ? "Minh chứng #" + a.id() : a.fileName();
        return a.size() > 0 ? name + " (" + formatSize(a.size()) + ")" : name;
    }

    /** Tom tat so luong: "2 ảnh, 1 video"; rong -> "Chưa có minh chứng". */
    public static String summary(List<AttachmentDto> items) {
        long videos = items.stream().filter(a -> kindOf(a) == Kind.VIDEO).count();
        long images = items.size() - videos;
        if (items.isEmpty()) {
            return EMPTY_TEXT;
        }
        List<String> parts = new ArrayList<>();
        if (images > 0) {
            parts.add(images + " ảnh");
        }
        if (videos > 0) {
            parts.add(videos + " video");
        }
        return String.join(", ", parts);
    }

    /**
     * Danh sach minh chung tu DTO. Backend cu chua tra "attachments" -> dung attachmentIds (coi nhu anh).
     */
    public static List<AttachmentDto> of(List<AttachmentDto> attachments, List<Long> attachmentIds) {
        if (attachments != null && !attachments.isEmpty()) {
            return List.copyOf(attachments);
        }
        if (attachmentIds == null) {
            return List.of();
        }
        return attachmentIds.stream().map(id -> new AttachmentDto(id, "Ảnh #" + id, "image/*", 0)).toList();
    }

    /**
     * Ly do khong duoc them minh chung cho ket qua Test Run (hien tooltip tren nut bi khoa); null = duoc them.
     *
     * @param canRun   nguoi dung duoc chay Test Run (PM, Tester - xem MenuAccess.canRunTests)
     * @param executed ket qua da duoc thuc thi (co executedAt)
     */
    public static String testRunLockReason(Role role, boolean canRun, TestRunStatus runStatus, boolean executed) {
        if (role == Role.ADMIN) {
            return "Admin chỉ được xem minh chứng";
        }
        if (!canRun) {
            return "Chỉ Tester hoặc Project Manager được thêm minh chứng cho kết quả thực thi";
        }
        if (runStatus == TestRunStatus.COMPLETED) {
            return "Đợt kiểm thử đã hoàn thành - không thêm được minh chứng";
        }
        if (!executed) {
            return "Thực thi Test Case trước khi thêm minh chứng";
        }
        return null;
    }

    /**
     * Ly do khong duoc xoa minh chung (tooltip nut "Xóa minh chứng"); null = duoc xoa.
     * Cung luat voi backend: nguoi tai len hoac PM; Admin chi xem.
     *
     * @param userId      nguoi dang dang nhap
     * @param contextLock ly do khoa chung cho ca danh sach (vd. dot da hoan thanh); null = khong co
     */
    public static String deleteLockReason(AttachmentDto a, Long userId, Role role, String contextLock) {
        if (role == Role.ADMIN) {
            return "Admin chỉ được xem minh chứng";
        }
        if (contextLock != null) {
            return contextLock;
        }
        if (a == null) {
            return "Chọn một minh chứng để xóa";
        }
        if (role == null) {
            return "Bạn không có quyền xóa minh chứng";
        }
        if (role == Role.PROJECT_MANAGER || a.uploadedById() == null || a.uploadedById().equals(userId)) {
            return null;   // uploadedById null: backend cu chua tra -> de backend tu kiem tra
        }
        return "Chỉ người tải lên hoặc Project Manager được xóa minh chứng này";
    }

    /** Khoa xoa minh chung cua ket qua Test Run: dot da hoan thanh thi giu bang chung (backend cung chan). */
    public static String testRunDeleteLock(TestRunStatus runStatus) {
        return runStatus == TestRunStatus.COMPLETED ? "Đợt kiểm thử đã hoàn thành - không xóa được minh chứng" : null;
    }

    /** Cau hoi xac nhan truoc khi xoa. */
    public static String deleteConfirm(AttachmentDto a) {
        return "Xóa " + (kindOf(a) == Kind.VIDEO ? "video" : "ảnh") + " minh chứng \"" + label(a)
                + "\"?\nTệp sẽ bị xóa hẳn khỏi hệ thống, không khôi phục được.";
    }

    /** Duoi tep tam khi tai video ve de trinh phat mac dinh nhan dung loai. */
    public static String tempSuffix(AttachmentDto a) {
        String type = a.contentType() == null ? "" : a.contentType().toLowerCase(Locale.ROOT);
        if (type.equals("video/webm")) {
            return ".webm";
        }
        if (type.startsWith("video/")) {
            return ".mp4";
        }
        String name = a.fileName() == null ? "" : a.fileName();
        int dot = name.lastIndexOf('.');
        return dot >= 0 && name.length() - dot <= 6 ? name.substring(dot).toLowerCase(Locale.ROOT) : ".bin";
    }
}
