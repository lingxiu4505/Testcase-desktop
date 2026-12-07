package com.tcm.backend.storage;

import com.tcm.backend.config.TcmProperties;
import com.tcm.backend.shared.BusinessException;
import com.tcm.backend.shared.CurrentUser;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Set;
import java.util.UUID;

/** Luu tep tren dia cua server; DB chi giu metadata. */
@Service
public class FileStorageService {

    private static final Set<String> ALLOWED = Set.of("image/png", "image/jpeg", "image/gif", "image/webp");

    private final Path root;
    private final AttachmentRepository attachmentRepository;

    public FileStorageService(TcmProperties props, AttachmentRepository attachmentRepository) throws IOException {
        this.root = Path.of(props.storage().rootDir()).toAbsolutePath().normalize();
        this.attachmentRepository = attachmentRepository;
        Files.createDirectories(root);
    }

    @Transactional
    public Attachment store(Attachment.OwnerType ownerType, Long ownerId, MultipartFile file) {
        if (!ALLOWED.contains(file.getContentType())) {
            throw BusinessException.badRequest("UNSUPPORTED_FILE", "Chi chap nhan anh PNG/JPEG/GIF/WEBP");
        }
        String stored = UUID.randomUUID() + "-" + Path.of(String.valueOf(file.getOriginalFilename())).getFileName();
        try {
            file.transferTo(root.resolve(stored));
        } catch (IOException e) {
            throw new IllegalStateException("Khong luu duoc tep", e);
        }
        Attachment a = new Attachment();
        a.setOwnerType(ownerType);
        a.setOwnerId(ownerId);
        a.setFileName(file.getOriginalFilename());
        a.setStoragePath(stored);
        a.setContentType(file.getContentType());
        a.setSizeBytes(file.getSize());
        a.setUploadedBy(CurrentUser.get());
        return attachmentRepository.save(a);
    }

    public Resource load(Attachment a) {
        return new FileSystemResource(root.resolve(a.getStoragePath()));
    }
}
