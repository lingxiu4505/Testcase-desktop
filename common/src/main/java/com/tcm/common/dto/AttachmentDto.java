package com.tcm.common.dto;

/**
 * Minh chung (anh hoac video) dinh kem Bug / ket qua Test Run.
 *
 * @param contentType loai tep do backend nhan dang tu noi dung (magic bytes), vd. image/png, video/mp4
 * @param size        dung luong tep (byte)
 * @param uploadedById nguoi tai len (de desktop biet ai duoc xoa); null = backend cu chua tra
 */
public record AttachmentDto(Long id, String fileName, String contentType, long size, Long uploadedById) {

    /** Giu tuong thich voi code cu (chua co nguoi tai len). */
    public AttachmentDto(Long id, String fileName, String contentType, long size) {
        this(id, fileName, contentType, size, null);
    }

    /** Dung luong toi da 1 anh minh chung (20MB). */
    public static final long MAX_IMAGE_BYTES = 20L * 1024 * 1024;

    /** Dung luong toi da 1 video minh chung (100MB). */
    public static final long MAX_VIDEO_BYTES = 100L * 1024 * 1024;
}
