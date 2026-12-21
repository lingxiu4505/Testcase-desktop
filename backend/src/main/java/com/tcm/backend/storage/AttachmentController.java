package com.tcm.backend.storage;

import com.tcm.common.api.ApiPaths;
import lombok.RequiredArgsConstructor;
import org.springframework.core.io.Resource;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.nio.charset.StandardCharsets;

/**
 * TV3 - Minh chung anh / video (Test Result / Bug). Chi thanh vien du an cua doi tuong chu moi truy cap duoc.
 * Tai ve tra FileSystemResource -> Spring stream tung khoi tu dia (ho tro ca Range), khong doc ca tep vao RAM.
 */
@RestController
@RequestMapping(ApiPaths.ATTACHMENTS)
@RequiredArgsConstructor
public class AttachmentController {

    private final FileStorageService storageService;

    /** ?ownerType=TEST_RESULT|BUG&ownerId=... + part "file"; tra ve id tep. */
    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public Long upload(@RequestParam Attachment.OwnerType ownerType, @RequestParam Long ownerId,
                       @RequestParam("file") MultipartFile file) {
        return storageService.store(ownerType, ownerId, file).getId();
    }

    @GetMapping("/{id}")
    public ResponseEntity<Resource> download(@PathVariable Long id) {
        Attachment a = storageService.get(id);
        return ResponseEntity.ok()
                .contentType(a.getContentType() == null ? MediaType.APPLICATION_OCTET_STREAM
                        : MediaType.parseMediaType(a.getContentType()))
                .header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.inline()
                        .filename(a.getFileName(), StandardCharsets.UTF_8).build().toString())
                .body(storageService.load(a));
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) {
        storageService.delete(id);
    }
}
