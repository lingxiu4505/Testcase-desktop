package com.tcm.desktop.api;

import com.fasterxml.jackson.core.type.TypeReference;
import com.tcm.common.api.ApiPaths;
import com.tcm.common.dto.BugDto;
import com.tcm.common.dto.TestResultDto;
import com.tcm.common.dto.TestRunDto;
import com.tcm.common.enums.TestRunStatus;
import com.tcm.common.enums.TestStatus;

import java.io.IOException;
import java.net.http.HttpResponse;
import java.nio.file.Path;
import java.util.List;
import java.util.Locale;

/** TV3 - Goi REST thuc thi kiem thu (SRS 3.6) + minh chung anh / video. Goi tu UI phai boc trong FxAsync.run(...). */
public final class TestRunApi {

    private TestRunApi() {
    }

    public static List<TestRunDto> list(long projectId) {
        return ApiClient.get(base(projectId), new TypeReference<>() { });
    }

    public static TestRunDto get(long projectId, long runId) {
        return ApiClient.get(base(projectId) + "/" + runId, new TypeReference<>() { });
    }

    public static TestRunDto create(long projectId, TestRunDto dto) {
        return ApiClient.post(base(projectId), dto, new TypeReference<>() { });
    }

    public static TestRunDto changeStatus(long projectId, long runId, TestRunStatus status) {
        return ApiClient.patch(base(projectId) + "/" + runId + "/status?value=" + status.name(), new TypeReference<>() { });
    }

    public static void delete(long projectId, long runId) {
        ApiClient.delete(base(projectId) + "/" + runId);
    }

    /** Ket qua hien tai cua dot (lan thuc thi moi nhat cua moi Test Case). */
    public static List<TestResultDto> results(long projectId, long runId) {
        return ApiClient.get(base(projectId) + "/" + runId + "/results", new TypeReference<>() { });
    }

    /** Nhap ket qua. Ket qua da nhap truoc do -> backend tao lan thuc thi moi, tra ve dong moi (id moi). */
    public static TestResultDto record(long projectId, long resultId, TestStatus status, String actualResult,
                                       String note) {
        TestResultDto body = new TestResultDto(resultId, null, null, null, status, actualResult, note, null, List.of());
        return ApiClient.put(base(projectId) + "/results/" + resultId, body, new TypeReference<>() { });
    }

    // ------------------------------------------------------------------ Minh chung (anh / video)

    /** Tai minh chung (anh hoac video) len cho 1 ket qua thuc thi; tep doc dan tu dia, tra ve id tep. */
    public static Long uploadEvidence(long resultId, Path file) {
        HttpResponse<byte[]> res = BugApi.postFile(ApiPaths.ATTACHMENTS + "?ownerType=TEST_RESULT&ownerId=" + resultId,
                file, evidenceContentType(file.getFileName().toString()));
        try {
            return ApiClient.JSON.readValue(res.body(), Long.class);
        } catch (IOException e) {
            throw new ApiException(res.statusCode(), "BAD_RESPONSE", "Phản hồi từ máy chủ không hợp lệ");
        }
    }

    /** Noi dung anh (<= 20MB) de xem truoc; video dung downloadAttachmentTo. */
    public static byte[] downloadAttachment(long attachmentId) {
        return TestCaseApi.downloadBytes(ApiPaths.ATTACHMENTS + "/" + attachmentId);
    }

    /** Tai minh chung ve tep (ghi dan xuong dia, khong doc ca tep vao RAM). */
    public static Path downloadAttachmentTo(long attachmentId, Path target) {
        return BugApi.downloadAttachmentTo(attachmentId, target);
    }

    public static void deleteAttachment(long attachmentId) {
        ApiClient.delete(ApiPaths.ATTACHMENTS + "/" + attachmentId);
    }

    /** Content-Type theo duoi tep (backend chi nhan PNG/JPEG/GIF/WEBP). */
    public static String imageContentType(String fileName) {
        String name = fileName.toLowerCase(Locale.ROOT);
        if (name.endsWith(".png")) {
            return "image/png";
        }
        if (name.endsWith(".jpg") || name.endsWith(".jpeg")) {
            return "image/jpeg";
        }
        if (name.endsWith(".gif")) {
            return "image/gif";
        }
        if (name.endsWith(".webp")) {
            return "image/webp";
        }
        return "application/octet-stream";
    }

    /**
     * Content-Type minh chung theo duoi tep: anh nhu imageContentType, them video MP4/M4V/WEBM.
     * Chi la goi y - backend nhan dang lai bang noi dung tep (magic bytes).
     */
    public static String evidenceContentType(String fileName) {
        String name = fileName.toLowerCase(Locale.ROOT);
        if (name.endsWith(".mp4") || name.endsWith(".m4v")) {
            return "video/mp4";
        }
        if (name.endsWith(".webm")) {
            return "video/webm";
        }
        return imageContentType(fileName);
    }

    // ------------------------------------------------------------------ Bug tu ket qua Fail

    /**
     * Tao Bug tu ket qua Fail (SRS 3.7) bang API Bug san co (TV4).
     * Dat o day de man hinh Test Run khong phu thuoc lop BugApi cua mang Bug.
     */
    public static BugDto createBug(long projectId, BugDto bug) {
        return ApiClient.post(Paths.of(ApiPaths.BUGS, projectId), bug, new TypeReference<>() { });
    }

    private static String base(long projectId) {
        return Paths.of(ApiPaths.TEST_RUNS, projectId);
    }
}
