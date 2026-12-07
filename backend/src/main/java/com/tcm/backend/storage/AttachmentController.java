package com.tcm.backend.storage;

import com.tcm.backend.shared.BusinessException;
import com.tcm.common.api.ApiPaths;
import lombok.RequiredArgsConstructor;
import org.springframework.core.io.Resource;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping(ApiPaths.ATTACHMENTS)
@RequiredArgsConstructor
public class AttachmentController {

    private final FileStorageService storageService;
    private final AttachmentRepository attachmentRepository;

    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public Long upload(@RequestParam Attachment.OwnerType ownerType, @RequestParam Long ownerId,
                       @RequestParam("file") MultipartFile file) {
        return storageService.store(ownerType, ownerId, file).getId();
    }

    @GetMapping("/{id}")
    public ResponseEntity<Resource> download(@PathVariable Long id) {
        Attachment a = attachmentRepository.findById(id).orElseThrow(() -> BusinessException.notFound("Attachment", id));
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(a.getContentType()))
                .body(storageService.load(a));
    }
}
