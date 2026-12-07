package com.tcm.backend.storage;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface AttachmentRepository extends JpaRepository<Attachment, Long> {
    List<Attachment> findByOwnerTypeAndOwnerId(Attachment.OwnerType ownerType, Long ownerId);
}
