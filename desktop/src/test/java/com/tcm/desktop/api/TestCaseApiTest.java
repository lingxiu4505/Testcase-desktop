package com.tcm.desktop.api;

import com.tcm.common.enums.Priority;
import com.tcm.common.enums.TestStatus;
import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TestCaseApiTest {

    @Test
    void filterRong_khongCoQueryString() {
        assertEquals("", TestCaseApi.Filter.none().toQueryString());
        assertEquals("", new TestCaseApi.Filter("  ", null, null, null, null, null, false).toQueryString());
    }

    @Test
    void filter_maHoaTuKhoaVaGhepThamSo() {
        TestCaseApi.Filter f = new TestCaseApi.Filter(" Đăng nhập 50% ", 3L, 9L, Priority.HIGH, TestStatus.FAIL, 7L, false);
        assertEquals("?keyword=%C4%90%C4%83ng+nh%E1%BA%ADp+50%25&moduleId=3&requirementId=9&priority=HIGH"
                + "&status=FAIL&assigneeId=7", f.toQueryString());
    }

    @Test
    void filterChuaPhanCong_boQuaAssigneeId() {
        TestCaseApi.Filter f = new TestCaseApi.Filter(null, null, null, null, null, 7L, true);
        assertEquals("?unassigned=true", f.toQueryString());
    }

    @Test
    void multipart_coContentTypeCuaTep() {
        String s = new String(TestCaseApi.multipartBody("B", "anh \"1\".png", "image/png", new byte[]{1, 2}),
                StandardCharsets.UTF_8);
        assertTrue(s.startsWith("--B\r\nContent-Disposition: form-data; name=\"file\"; filename=\"anh _1_.png\""));
        assertTrue(s.contains("Content-Type: image/png\r\n\r\n"));
        assertTrue(s.endsWith("\r\n--B--\r\n"));
    }

    @Test
    void loiImport_gopChiTietTungDong() {
        String body = "{\"status\":400,\"code\":\"IMPORT_INVALID_ROWS\",\"message\":\"File Excel co 2 loi\","
                + "\"details\":[\"Dong 3: thieu Test Steps\",\"Dong 5: Priority 'x' khong hop le\"]}";
        ApiException e = TestCaseApi.error(400, body);
        assertEquals("IMPORT_INVALID_ROWS", e.code());
        assertEquals("File Excel co 2 loi\n- Dong 3: thieu Test Steps\n- Dong 5: Priority 'x' khong hop le",
                e.getMessage());
    }

    @Test
    void loiKhongPhaiApiError_dungThongBaoTheoMaHttp() {
        assertEquals("FORBIDDEN", TestCaseApi.error(403, "").code());
        assertEquals("FILE_TOO_LARGE", TestCaseApi.error(413, "<html>").code());
        assertEquals("BAD_RESPONSE", TestCaseApi.error(500, null).code());
    }

    @Test
    void contentTypeAnhTheoDuoiTep() {
        assertEquals("image/png", TestRunApi.imageContentType("A.PNG"));
        assertEquals("image/jpeg", TestRunApi.imageContentType("a.jpeg"));
        assertEquals("image/jpeg", TestRunApi.imageContentType("a.jpg"));
        assertEquals("image/gif", TestRunApi.imageContentType("a.gif"));
        assertEquals("image/webp", TestRunApi.imageContentType("a.webp"));
        assertEquals("application/octet-stream", TestRunApi.imageContentType("a.bmp"));
    }
}
