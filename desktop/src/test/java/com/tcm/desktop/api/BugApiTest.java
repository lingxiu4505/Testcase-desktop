package com.tcm.desktop.api;

import com.tcm.common.enums.BugStatus;
import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class BugApiTest {

    @Test
    void duongDanChuyenTrangThai_maHoaGhiChu() {
        assertEquals("/api/v1/projects/3/bugs/7/status?status=FIXED",
                BugApi.transitionPath(3, 7, BugStatus.FIXED, null));
        assertEquals("/api/v1/projects/3/bugs/7/status?status=FIXED",
                BugApi.transitionPath(3, 7, BugStatus.FIXED, "  "));
        assertEquals("/api/v1/projects/3/bugs/7/status?status=REOPENED&comment=V%E1%BA%ABn+l%E1%BB%97i+%26+treo",
                BugApi.transitionPath(3, 7, BugStatus.REOPENED, " Vẫn lỗi & treo "));
    }

    @Test
    void contentTypeTheoDuoiAnh() {
        assertEquals("image/png", BugApi.imageContentType("a.PNG"));
        assertEquals("image/jpeg", BugApi.imageContentType("a.jpeg"));
        assertEquals("image/jpeg", BugApi.imageContentType("a.jpg"));
        assertEquals("image/gif", BugApi.imageContentType("a.gif"));
        assertEquals("image/webp", BugApi.imageContentType("a.webp"));
        assertEquals("application/octet-stream", BugApi.imageContentType("a.txt"));
    }

    @Test
    void multipartCoContentTypeAnh() {
        String s = new String(BugApi.multipartBody("B", "loi \"1\".png", "image/png", "IMG".getBytes()),
                StandardCharsets.UTF_8);
        assertTrue(s.startsWith("--B\r\nContent-Disposition: form-data; name=\"file\"; filename=\"loi _1_.png\"; filename*=UTF-8''loi%20%221%22.png\r\n"));
        assertTrue(s.contains("Content-Type: image/png\r\n\r\nIMG\r\n--B--\r\n"));
    }

    @Test
    void loiTuBackend_uuTienApiError() {
        byte[] body = ("{\"status\":400,\"code\":\"INVALID_TRANSITION\",\"message\":\"Khong the chuyen\","
                + "\"details\":[]}").getBytes(StandardCharsets.UTF_8);
        ApiException e = BugApi.toApiException(400, body);
        assertEquals("INVALID_TRANSITION", e.code());
        assertEquals("Khong the chuyen", e.getMessage());

        assertEquals(403, BugApi.toApiException(403, new byte[0]).status());
        assertEquals("BAD_RESPONSE", BugApi.toApiException(500, "<html>".getBytes()).code());
    }
}
