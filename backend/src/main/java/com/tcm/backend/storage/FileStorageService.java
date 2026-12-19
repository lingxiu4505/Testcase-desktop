package com.tcm.backend.storage;

import com.tcm.backend.bug.BugRepository;
import com.tcm.backend.config.TcmProperties;
import com.tcm.backend.project.ProjectAccess;
import com.tcm.backend.shared.BusinessException;
import com.tcm.backend.shared.CurrentUser;
import com.tcm.backend.testrun.TestResultRepository;
import com.tcm.backend.user.User;
import com.tcm.common.enums.Role;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * Luu tep tren dia cua server; DB chi giu metadata. Anh minh chung gan voi Test Result hoac Bug:
 * nguoi dung phai thuoc du an cua doi tuong do moi tai len / xem / xoa duoc.
 */
@Service
public class FileStorageService {

    static final Set<String> ALLOWED = Set.of("image/png", "image/jpeg", "image/gif", "image/webp");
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
                    "Admin chỉ được xem ảnh minh chứng, không tải lên");
        }
        if (file == null || file.isEmpty()) {
            throw BusinessException.badRequest("EMPTY_FILE", "Tệp rỗng");
        }
        String declared = file.getContentType();
        if (declared == null || !ALLOWED.contains(declared)) {
            throw BusinessException.badRequest("UNSUPPORTED_FILE", "Chỉ chấp nhận ảnh PNG/JPEG/GIF/WEBP");
        }
        // Content-Type do nguoi gui tu khai -> doc "chu ky" o dau tep de chac la anh that
        String contentType = detectImageType(readHead(file));
        if (contentType == null) {
            throw BusinessException.badRequest("UNSUPPORTED_FILE",
                    "Tệp không phải ảnh hợp lệ - chỉ chấp nhận ảnh PNG/JPEG/GIF/WEBP");
        }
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
        a.setContentType(contentType);
        a.setSizeBytes(file.getSize());
        a.setUploadedBy(CurrentUser.get());
        return attachmentRepository.save(a);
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
        Long projectId = checkOwnerAccess(a.getOwnerType(), a.getOwnerId());
        User me = CurrentUser.get();
        if (me.getRole() == Role.ADMIN) {
            throw new BusinessException(HttpStatus.FORBIDDEN, "ATTACHMENT_FORBIDDEN",
                    "Admin chỉ được xem ảnh minh chứng, không xóa");
        }
        if (!a.getUploadedBy().getId().equals(me.getId())) {
            projectAccess.checkProjectManager(projectId);
        }
        attachmentRepository.delete(a);
        try {
            Files.deleteIfExists(root.resolve(a.getStoragePath()));
        } catch (IOException ignored) {
            // tep mo coi tren dia khong anh huong du lieu
        }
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
        List<Path> files = orphans.stream().map(a -> root.resolve(a.getStoragePath())).toList();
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
            return in.readNBytes(12);
        } catch (IOException e) {
            throw BusinessException.badRequest("UNSUPPORTED_FILE", "Không đọc được tệp");
        }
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
            name = "image";
        }
        return name.length() > MAX_FILE_NAME_LENGTH ? name.substring(name.length() - MAX_FILE_NAME_LENGTH) : name;
    }

    /** Ten luu tren dia: chi giu ky tu an toan tren moi he dieu hanh. */
    static String safeName(String name) {
        String safe = name.replaceAll("[^A-Za-z0-9._-]", "_");
        return safe.length() > 100 ? safe.substring(safe.length() - 100) : safe;
    }
}
