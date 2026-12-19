package com.tcm.backend.storage;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.Collection;
import java.util.List;

public interface AttachmentRepository extends JpaRepository<Attachment, Long> {
    List<Attachment> findByOwnerTypeAndOwnerId(Attachment.OwnerType ownerType, Long ownerId);

    List<Attachment> findByOwnerTypeAndOwnerIdInOrderByIdAsc(Attachment.OwnerType ownerType, Collection<Long> ownerIds);

    /**
     * Tep dinh kem ma doi tuong chu (Bug / Test Result) khong con ton tai.
     * Bang attachments khong co khoa ngoai toi chu (da hinh) nen CSDL khong tu xoa theo.
     */
    @Query(value = """
            SELECT a.* FROM attachments a
            WHERE (a.owner_type = 'BUG' AND NOT EXISTS (SELECT 1 FROM bugs b WHERE b.id = a.owner_id))
               OR (a.owner_type = 'TEST_RESULT' AND NOT EXISTS (SELECT 1 FROM test_results r WHERE r.id = a.owner_id))
            """, nativeQuery = true)
    List<Attachment> findOrphans();
}
