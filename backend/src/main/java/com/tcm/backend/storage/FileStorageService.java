package com.tcm.backend.storage;

import com.tcm.backend.bug.BugRepository;
import com.tcm.backend.config.TcmProperties;
import com.tcm.backend.project.ProjectAccess;
import com.tcm.backend.shared.BusinessException;
import com.tcm.backend.shared.CurrentUser;
import com.tcm.backend.testrun.TestResultRepository;
import com.tcm.backend.user.User;
import com.tcm.common.dto.AttachmentDto;
import com.tcm.common.enums.Role;
import com.tcm.common.enums.TestRunStatus;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Luu tep tren dia cua server; DB chi giu metadata. Minh chung (anh PNG/JPEG/GIF/WEBP toi da 20MB,
 * video MP4/WEBM toi da 100MB) gan voi Test Result hoac Bug; loai tep nhan dang bang magic bytes:
 * nguoi dung phai thuoc du an cua doi tuong do moi tai len / xem / xoa duoc.
 */
@Service
public class FileStorageService {

    /**
     * Brand chinh (byte 8-11) cua tep MP4 video; khong co "qt  " (.mov) va "M4A " / "M4B " (am thanh).
     * Luu y: tep am thanh dung brand chung (isom, mp42) khong phan biet duoc chi bang dau tep.
     */
    static final Set<String> MP4_BRANDS = Set.of(
            "isom", "iso2", "iso3", "iso4", "iso5", "iso6", "mp41", "mp42", "avc1", "dash",
            "M4V ", "M4VH", "M4VP", "mmp4", "MSNV");
    static final String UNSUPPORTED_MESSAGE =
            "Tệp không phải minh chứng hợp lệ - chỉ chấp nhận ảnh PNG/JPEG/GIF/WEBP hoặc video MP4/WEBM";
    /** Du dai de doc DocType trong EBML header cua WEBM (thuong nam trong ~40 byte dau). */
    private static final int HEAD_BYTES = 64;
    private static final long MB = 1024L * 1024;
    static final int MAX_FILE_NAME_LENGTH = 255;

    private final Path root;
    private final AttachmentRepository attachmentRepository;
    private final TestResultRepository testResultRepository;
    private final BugRepository bugRepository;
    private final ProjectAccess projectAccess;

    public FileStorageService(TcmProperties props, AttachmentRepository attachmentRepository,
                              TestResultRepository testResultRepository, BugRepository bugRepository,
                              ProjectAccess projectAccess) throws IOException {
        this.root = Path.of(props.storage().rootDir()).toAbsolutePath().normalize();
        this.attachmentRepository = attachmentRepository;
        this.testResultRepository = testResultRepository;
        this.bugRepository = bugRepository;
        this.projectAccess = projectAccess;
        Files.createDirectories(root);
    }

    @Transactional
    public Attachment store(Attachment.OwnerType ownerType, Long ownerId, MultipartFile file) {
        checkOwnerAccess(ownerType, ownerId);
        if (CurrentUser.get().getRole() == Role.ADMIN) {
            // Admin quan tri he thong, chi xem minh chung
            throw new BusinessException(HttpStatus.FORBIDDEN, "ATTACHMENT_FORBIDDEN",
                    "Admin chỉ được xem minh chứng, không tải lên");
        }
        if (file == null || file.isEmpty()) {
            throw BusinessException.badRequest("EMPTY_FILE", "Tệp rỗng");
        }
        // Khong tin duoi tep / Content-Type do client khai -> doc "chu ky" o dau tep
        MediaType type = detectType(readHead(file));
        if (type == null) {
            throw BusinessException.badRequest("UNSUPPORTED_FILE", UNSUPPORTED_MESSAGE);
        }
        checkSize(type, file.getSize());
        String originalName = displayName(file.getOriginalFilename());
        String stored = UUID.randomUUID() + "-" + safeName(originalName);
        try {
            file.transferTo(root.resolve(stored));
        } catch (IOException e) {
            throw new IllegalStateException("Không lưu được tệp", e);
        }
        Attachment a = new Attachment();
        a.setOwnerType(ownerType);
        a.setOwnerId(ownerId);
        a.setFileName(originalName);
        a.setStoragePath(stored);
        a.setContentType(type.mime());
        a.setSizeBytes(file.getSize());
        a.setUploadedBy(CurrentUser.get());
        return attachmentRepository.save(a);
    }

    /**
     * Minh chung cua nhieu doi tuong chu (Bug / Test Result) theo thu tu tai len, nhom theo ownerId.
     * Dung cho BugDto / TestResultDto (danh sach attachments + attachmentIds).
     */
    @Transactional(readOnly = true)
    public Map<Long, List<AttachmentDto>> attachmentsOf(Attachment.OwnerType ownerType, Collection<Long> ownerIds) {
        if (ownerIds == null || ownerIds.isEmpty()) {
            return Map.of();
        }
        Map<Long, List<AttachmentDto>> result = new HashMap<>();
        for (Attachment a : attachmentRepository.findByOwnerTypeAndOwnerIdInOrderByIdAsc(ownerType, ownerIds)) {
            result.computeIfAbsent(a.getOwnerId(), k -> new ArrayList<>()).add(toDto(a));
        }
        return result;
    }

    public static AttachmentDto toDto(Attachment a) {
        return new AttachmentDto(a.getId(), a.getFileName(), a.getContentType(), a.getSizeBytes(),
                a.getUploadedBy() == null ? null : a.getUploadedBy().getId());
    }

    /** Lay metadata tep dinh kem va kiem tra nguoi dung duoc xem (thuoc du an cua doi tuong chu). */
    @Transactional(readOnly = true)
    public Attachment get(Long id) {
        Attachment a = attachmentRepository.findById(id).orElseThrow(() -> BusinessException.notFound("Attachment", id));
        checkOwnerAccess(a.getOwnerType(), a.getOwnerId());
        return a;
    }

    public Resource load(Attachment a) {
        return new FileSystemResource(root.resolve(a.getStoragePath()));
    }

    /** Xoa: nguoi tai len, hoac PM cua du an (Admin chi xem). */
    @Transactional
    public void delete(Long id) {
        Attachment a = attachmentRepository.findById(id).orElseThrow(() -> BusinessException.notFound("Attachment", id));
        checkOwnerAccess(a.getOwnerType(), a.getOwnerId());   // thuoc du an; PM ben duoi la PM cua du an nay
        User me = CurrentUser.get();
        if (me.getRole() == Role.ADMIN) {
            throw new BusinessException(HttpStatus.FORBIDDEN, "ATTACHMENT_FORBIDDEN",
                    "Admin chỉ được xem minh chứng, không xóa");
        }
        if (a.getOwnerType() == Attachment.OwnerType.TEST_RESULT && testResultRepository.findById(a.getOwnerId())
                .map(r -> r.getTestRun().getStatus() == TestRunStatus.COMPLETED).orElse(false)) {
            // giu bang chung cua ket qua da chot
            throw BusinessException.badRequest("RUN_COMPLETED",
                    "Đợt kiểm thử đã hoàn thành - không xóa được minh chứng");
        }
        if (!a.getUploadedBy().getId().equals(me.getId()) && me.getRole() != Role.PROJECT_MANAGER) {
            throw new BusinessException(HttpStatus.FORBIDDEN, "ATTACHMENT_FORBIDDEN",
                    "Chỉ người tải lên hoặc Project Manager của dự án được xóa minh chứng này");
        }
        attachmentRepository.delete(a);
        deleteFilesAfterCommit(List.of(root.resolve(a.getStoragePath())));
    }

    /**
     * Xoa tep dinh kem "mo coi" sau khi xoa du an / Test Run / Test Case (Bug, Test Result bi xoa theo cascade
     * cua CSDL nhung attachments thi khong). Goi trong cung transaction, SAU lenh xoa.
     * Tep tren dia chi bi xoa khi transaction commit thanh cong.
     */
    @Transactional
    public void purgeOrphans() {
        attachmentRepository.flush();   // day lenh xoa dang cho xuong CSDL truoc khi tim mo coi
        List<Attachment> orphans = attachmentRepository.findOrphans();
        if (orphans.isEmpty()) {
            return;
        }
        attachmentRepository.deleteAllInBatch(orphans);
        deleteFilesAfterCommit(orphans.stream().map(a -> root.resolve(a.getStoragePath())).toList());
    }

    /** Xoa tep tren dia chi khi transaction commit thanh cong (rollback thi giu tep, khop voi DB). */
    private static void deleteFilesAfterCommit(List<Path> files) {
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    deleteFiles(files);
                }
            });
        } else {
            deleteFiles(files);
        }
    }

    private static void deleteFiles(List<Path> files) {
        for (Path f : files) {
            try {
                Files.deleteIfExists(f);
            } catch (IOException ignored) {
                // tep mo coi tren dia khong anh huong du lieu
            }
        }
    }

    /** Doi tuong chu phai ton tai va nguoi dung thuoc du an cua no; tra ve projectId. */
    private Long checkOwnerAccess(Attachment.OwnerType ownerType, Long ownerId) {
        if (ownerType == null || ownerId == null) {
            throw BusinessException.badRequest("VALIDATION_ERROR", "Thiếu đối tượng đính kèm");
        }
        Long projectId = switch (ownerType) {
            case TEST_RESULT -> testResultRepository.findById(ownerId)
                    .map(r -> r.getTestRun().getProject().getId())
                    .orElseThrow(() -> BusinessException.notFound("TestResult", ownerId));
            case BUG -> bugRepository.findById(ownerId)
                    .map(b -> b.getProject().getId())
                    .orElseThrow(() -> BusinessException.notFound("Bug", ownerId));
        };
        projectAccess.check(projectId);
        return projectId;
    }

    private static byte[] readHead(MultipartFile file) {
        try (var in = file.getInputStream()) {
            return in.readNBytes(HEAD_BYTES);
        } catch (IOException e) {
            throw BusinessException.badRequest("UNSUPPORTED_FILE", "Không đọc được tệp");
        }
    }

    /** Anh toi da 20MB, video toi da 100MB (multipart dat 100MB nen phai kiem rieng cho anh o day). */
    static void checkSize(MediaType type, long size) {
        long max = type.video() ? AttachmentDto.MAX_VIDEO_BYTES : AttachmentDto.MAX_IMAGE_BYTES;
        if (size > max) {
            throw new BusinessException(HttpStatus.PAYLOAD_TOO_LARGE, "FILE_TOO_LARGE",
                    (type.video() ? "Video" : "Ảnh") + " vượt quá " + max / MB + "MB (tệp của bạn: "
                            + megabytes(size) + "MB)");
        }
    }

    /** Dung luong theo MB, lam tron len 1 chu so thap phan (vd. 20.1, 135) de khong hien "20MB > 20MB". */
    static String megabytes(long bytes) {
        long tenths = (bytes * 10 + MB - 1) / MB;
        return tenths % 10 == 0 ? String.valueOf(tenths / 10) : (tenths / 10) + "." + (tenths % 10);
    }

    /** Loai minh chung nhan dang duoc tu noi dung tep. */
    record MediaType(String mime, boolean video) {
    }

    /** Nhan dien anh hoac video theo byte dau tep; null neu khong ho tro. */
    static MediaType detectType(byte[] head) {
        String image = detectImageType(head);
        if (image != null) {
            return new MediaType(image, false);
        }
        String video = detectVideoType(head);
        return video == null ? null : new MediaType(video, true);
    }

    /** Nhan dien anh theo byte dau tep (magic number); null neu khong phai PNG/JPEG/GIF/WEBP. */
    static String detectImageType(byte[] h) {
        if (h == null) {
            return null;
        }
        if (startsWith(h, 0, 0x89, 'P', 'N', 'G', 0x0D, 0x0A, 0x1A, 0x0A)) {
            return "image/png";
        }
        if (startsWith(h, 0, 0xFF, 0xD8, 0xFF)) {
            return "image/jpeg";
        }
        if (startsWith(h, 0, 'G', 'I', 'F', '8', '7', 'a') || startsWith(h, 0, 'G', 'I', 'F', '8', '9', 'a')) {
            return "image/gif";
        }
        if (startsWith(h, 0, 'R', 'I', 'F', 'F') && startsWith(h, 8, 'W', 'E', 'B', 'P')) {
            return "image/webp";
        }
        return null;
    }

    /**
     * Nhan dien video: WEBM (EBML 1A 45 DF A3 + DocType "webm" - chan Matroska .mkv) hoac
     * MP4 ("ftyp" o byte 4-7 + brand MP4 o byte 8-11).
     * Tu choi QuickTime .mov (brand "qt  ") va am thanh M4A/M4B - cung dung khung ftyp nhung khong phai MP4 video.
     */
    static String detectVideoType(byte[] h) {
        if (h == null) {
            return null;
        }
        if (startsWith(h, 0, 0x1A, 0x45, 0xDF, 0xA3)) {
            return "webm".equals(ebmlDocType(h)) ? "video/webm" : null;
        }
        if (startsWith(h, 4, 'f', 't', 'y', 'p') && h.length >= 12
                && MP4_BRANDS.contains(new String(h, 8, 4, StandardCharsets.ISO_8859_1))) {
            return "video/mp4";
        }
        return null;
    }

    /** DocType (phan tu EBML 0x4282) trong header; null neu khong thay. Kich thuoc la so nguyen do dai 1 byte. */
    static String ebmlDocType(byte[] h) {
        for (int i = 4; i + 2 < h.length; i++) {
            if ((h[i] & 0xFF) == 0x42 && (h[i + 1] & 0xFF) == 0x82 && (h[i + 2] & 0x80) != 0) {
                int len = h[i + 2] & 0x7F;
                if (i + 3 + len <= h.length) {
                    return new String(h, i + 3, len, StandardCharsets.ISO_8859_1);
                }
                return null;
            }
        }
        return null;
    }

    private static boolean startsWith(byte[] data, int offset, int... expected) {
        if (data.length < offset + expected.length) {
            return false;
        }
        for (int i = 0; i < expected.length; i++) {
            if ((data[offset + i] & 0xFF) != expected[i]) {
                return false;
            }
        }
        return true;
    }

    /** Ten hien thi: bo phan thu muc, gioi han do dai. */
    static String displayName(String originalFilename) {
        String name = originalFilename == null ? "" : originalFilename.replace('\\', '/');
        name = name.substring(name.lastIndexOf('/') + 1).strip();
        if (name.isEmpty()) {
            name = "minh-chung";
        }
        return name.length() > MAX_FILE_NAME_LENGTH ? name.substring(name.length() - MAX_FILE_NAME_LENGTH) : name;
    }

    /** Ten luu tren dia: chi giu ky tu an toan tren moi he dieu hanh. */
    static String safeName(String name) {
        String safe = name.replaceAll("[^A-Za-z0-9._-]", "_");
        return safe.length() > 100 ? safe.substring(safe.length() - 100) : safe;
    }
}
