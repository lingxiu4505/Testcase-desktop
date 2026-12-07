package com.tcm.backend.storage;

import com.tcm.backend.bug.BugRepository;
import com.tcm.backend.config.TcmProperties;
import com.tcm.backend.project.ProjectAccess;
import com.tcm.backend.shared.BusinessException;
import com.tcm.backend.shared.CurrentUser;
import com.tcm.backend.testrun.TestResultRepository;
import com.tcm.backend.user.User;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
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
        if (file == null || file.isEmpty()) {
            throw BusinessException.badRequest("EMPTY_FILE", "Tep rong");
        }
        String contentType = file.getContentType();
        if (contentType == null || !ALLOWED.contains(contentType)) {
            throw BusinessException.badRequest("UNSUPPORTED_FILE", "Chi chap nhan anh PNG/JPEG/GIF/WEBP");
        }
        try (InputStream in = file.getInputStream()) {
            if (!looksLike(contentType, in.readNBytes(12))) {
                throw BusinessException.badRequest("UNSUPPORTED_FILE", "Noi dung tep khong phai anh " + contentType);
            }
        } catch (IOException e) {
            throw BusinessException.badRequest("UNSUPPORTED_FILE", "Khong doc duoc tep");
        }
        String originalName = displayName(file.getOriginalFilename());
        String stored = UUID.randomUUID() + "-" + safeName(originalName);
        try {
            file.transferTo(root.resolve(stored));
        } catch (IOException e) {
            throw new IllegalStateException("Khong luu duoc tep", e);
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

    /** Xoa: nguoi tai len, hoac PM/Admin cua du an. */
    @Transactional
    public void delete(Long id) {
        Attachment a = attachmentRepository.findById(id).orElseThrow(() -> BusinessException.notFound("Attachment", id));
        Long projectId = checkOwnerAccess(a.getOwnerType(), a.getOwnerId());
        User me = CurrentUser.get();
        if (!a.getUploadedBy().getId().equals(me.getId())) {
            projectAccess.checkManage(projectId);
        }
        attachmentRepository.delete(a);
        try {
            Files.deleteIfExists(root.resolve(a.getStoragePath()));
        } catch (IOException ignored) {
            // tep mo coi tren dia khong anh huong du lieu
        }
    }

    /** Doi tuong chu phai ton tai va nguoi dung thuoc du an cua no; tra ve projectId. */
    private Long checkOwnerAccess(Attachment.OwnerType ownerType, Long ownerId) {
        if (ownerType == null || ownerId == null) {
            throw BusinessException.badRequest("VALIDATION_ERROR", "Thieu doi tuong dinh kem");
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

    /** Kiem tra chu ky dau tep de khong luu tep khac doi ten thanh anh. */
    static boolean looksLike(String contentType, byte[] head) {
        return switch (contentType) {
            case "image/png" -> startsWith(head, 0x89, 'P', 'N', 'G');
            case "image/jpeg" -> startsWith(head, 0xFF, 0xD8, 0xFF);
            case "image/gif" -> startsWith(head, 'G', 'I', 'F', '8');
            case "image/webp" -> startsWith(head, 'R', 'I', 'F', 'F') && head.length >= 12
                    && new String(Arrays.copyOfRange(head, 8, 12), StandardCharsets.US_ASCII).equals("WEBP");
            default -> false;
        };
    }

    private static boolean startsWith(byte[] head, int... expected) {
        if (head.length < expected.length) {
            return false;
        }
        for (int i = 0; i < expected.length; i++) {
            if ((head[i] & 0xFF) != expected[i]) {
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
