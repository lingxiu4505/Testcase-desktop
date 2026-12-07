package com.tcm.backend.bug;

import com.tcm.backend.storage.Attachment;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;

import java.util.Collection;
import java.util.List;

/**
 * Truy van anh minh chung cua Bug (bang attachments thuoc mang storage - TV3).
 * Dat o day de khong phai sua AttachmentRepository; chi doc, khong ghi.
 */
public interface BugAttachmentQueries extends Repository<Attachment, Long> {

    /** Moi dong: [ownerId (bugId), attachmentId], sap xep theo thu tu tai len. */
    @Query("select a.ownerId, a.id from Attachment a"
            + " where a.ownerType = :ownerType and a.ownerId in :ownerIds order by a.id")
    List<Object[]> findOwnerAndIds(Attachment.OwnerType ownerType, Collection<Long> ownerIds);
}
