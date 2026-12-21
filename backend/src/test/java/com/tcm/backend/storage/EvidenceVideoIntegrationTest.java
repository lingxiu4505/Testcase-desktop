package com.tcm.backend.storage;

import com.tcm.backend.bug.Tv4TestSupport;
import com.tcm.common.api.ApiPaths;
import com.tcm.common.enums.Role;
import com.tcm.common.enums.TestStatus;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.ResultActions;

import java.nio.charset.StandardCharsets;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Video minh chung (MP4/WEBM) cho Bug va ket qua Test Run: nhan dang noi dung, gioi han dung luong, quyen. */
class EvidenceVideoIntegrationTest extends Tv4TestSupport {

    private static final long MB = 1024L * 1024;
    private static final byte[] MP4 = FileStorageServiceTest.mp4("isom");
    private static final byte[] WEBM = FileStorageServiceTest.WEBM;
    private static final byte[] PNG = {(byte) 0x89, 'P', 'N', 'G', 0x0D, 0x0A, 0x1A, 0x0A, 0, 0, 0, 0x0D};

    private TestUser pm;
    private TestUser tester;
    private long projectId;
    private long resultId;
    private long bugId;

    @BeforeEach
    void setUp() throws Exception {
        pm = newUser(Role.PROJECT_MANAGER);
        tester = newUser(Role.TESTER);
        projectId = createProject(pm);
        addMember(pm, projectId, tester);
        long tc = createTestCase(projectId, pm, TestStatus.FAIL, tester, null);
        resultId = createResult(projectId, tc, tester, TestStatus.FAIL, "Loi 500");
        bugId = createBug(tester, projectId, "Video loi", "MAJOR");
    }

    @Test
    void nhanMp4VaWebm_theoNoiDung_dtoTraDungTenLoaiDungLuong() throws Exception {
        // client khai sai Content-Type -> backend van nhan dang theo magic bytes
        long mp4Id = Long.parseLong(uploadResult(tester, "quay man hinh.mp4", "application/octet-stream", MP4)
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString());
        uploadResult(tester, "loi.webm", "video/mp4", WEBM).andExpect(status().isOk());
        uploadResult(tester, "anh.mp4", "video/mp4", PNG).andExpect(status().isOk());

        long runId = testResultRepository.findById(resultId).orElseThrow().getTestRun().getId();
        mvc.perform(as(tester, get(path(ApiPaths.TEST_RUNS) + "/" + runId + "/results")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].attachmentIds", hasSize(3)))
                .andExpect(jsonPath("$[0].attachments[*].fileName", contains("quay man hinh.mp4", "loi.webm", "anh.mp4")))
                .andExpect(jsonPath("$[0].attachments[*].contentType", contains("video/mp4", "video/webm", "image/png")))
                .andExpect(jsonPath("$[0].attachments[0].id").value(mp4Id))
                .andExpect(jsonPath("$[0].attachments[0].size").value(MP4.length));

        // tai ve: dung loai, dung noi dung
        byte[] body = mvc.perform(as(tester, get(ApiPaths.ATTACHMENTS + "/" + mp4Id)))
                .andExpect(status().isOk())
                .andExpect(content().contentType("video/mp4"))
                .andReturn().getResponse().getContentAsByteArray();
        assertThat(body).isEqualTo(MP4);

        // Bug: duong upload rieng cua Bug tra BugDto co attachments
        mvc.perform(as(tester, multipart(bugs(projectId) + "/" + bugId + "/attachments")
                        .file(new MockMultipartFile("file", "tai hien.webm", "video/webm", WEBM))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.attachmentIds", hasSize(1)))
                .andExpect(jsonPath("$.attachments[0].fileName").value("tai hien.webm"))
                .andExpect(jsonPath("$.attachments[0].contentType").value("video/webm"))
                .andExpect(jsonPath("$.attachments[0].size").value(WEBM.length));
        mvc.perform(as(pm, get(bugs(projectId))))
                .andExpect(jsonPath("$[0].attachments[0].contentType").value("video/webm"));
    }

    @Test
    void tuChoiTepGiaMp4VaMov() throws Exception {
        uploadResult(tester, "gia.mp4", "video/mp4", "day la van ban, khong phai video".getBytes(StandardCharsets.UTF_8))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("UNSUPPORTED_FILE"))
                .andExpect(jsonPath("$.message").value(FileStorageService.UNSUPPORTED_MESSAGE));
        uploadResult(tester, "quay.mov", "video/quicktime", FileStorageServiceTest.mp4("qt  "))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("UNSUPPORTED_FILE"));
        uploadResult(tester, "nhac.mp4", "video/mp4", FileStorageServiceTest.mp4("M4A "))
                .andExpect(status().isBadRequest());
        mvc.perform(as(tester, multipart(bugs(projectId) + "/" + bugId + "/attachments")
                        .file(new MockMultipartFile("file", "gia.mp4", "video/mp4", "abc".getBytes()))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("UNSUPPORTED_FILE"));
    }

    @Test
    void anhQua20MbVaVideoQua100MbBiTuChoi() throws Exception {
        byte[] bigPng = new byte[(int) (20 * MB) + 1];
        System.arraycopy(PNG, 0, bigPng, 0, PNG.length);
        uploadResult(tester, "to.png", "image/png", bigPng)
                .andExpect(status().isPayloadTooLarge())
                .andExpect(jsonPath("$.code").value("FILE_TOO_LARGE"))
                .andExpect(jsonPath("$.message").value("Ảnh vượt quá 20MB (tệp của bạn: 20.1MB)"));

        // MockMvc khong ap gioi han multipart -> gia lap tep 135MB bang getSize() (khong cap phat 135MB that)
        MockMultipartFile bigVideo = new MockMultipartFile("file", "dai.mp4", "video/mp4", MP4) {
            @Override
            public long getSize() {
                return 135 * MB;
            }
        };
        mvc.perform(as(tester, multipart(bugs(projectId) + "/" + bugId + "/attachments").file(bigVideo)))
                .andExpect(status().isPayloadTooLarge())
                .andExpect(jsonPath("$.message").value("Video vượt quá 100MB (tệp của bạn: 135MB)"));
        mvc.perform(as(tester, get(bugs(projectId) + "/" + bugId)))
                .andExpect(jsonPath("$.attachments", hasSize(0)));
    }

    @Test
    void adminKhongDinhKemDuocVideo() throws Exception {
        TestUser admin = admin();
        uploadResult(admin, "a.mp4", "video/mp4", MP4)
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("ATTACHMENT_FORBIDDEN"))
                .andExpect(jsonPath("$.message").value("Admin chỉ được xem minh chứng, không tải lên"));
        mvc.perform(as(admin, multipart(bugs(projectId) + "/" + bugId + "/attachments")
                        .file(new MockMultipartFile("file", "a.mp4", "video/mp4", MP4))))
                .andExpect(status().isForbidden());
        // Admin van xem duoc video do thanh vien tai len
        long id = Long.parseLong(uploadResult(tester, "a.mp4", "video/mp4", MP4)
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString());
        mvc.perform(as(admin, get(ApiPaths.ATTACHMENTS + "/" + id)).accept(MediaType.ALL))
                .andExpect(status().isOk());
    }

    @Test
    void xoaMinhChung_nguoiTaiLenHoacPm_tepBiXoaKhoiDia() throws Exception {
        TestUser otherTester = newUser(Role.TESTER);
        TestUser dev = newUser(Role.DEVELOPER);
        addMember(pm, projectId, otherTester);
        addMember(pm, projectId, dev);

        long videoId = Long.parseLong(uploadResult(tester, "a.mp4", "video/mp4", MP4)
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString());
        long runId = testResultRepository.findById(resultId).orElseThrow().getTestRun().getId();
        mvc.perform(as(tester, get(path(ApiPaths.TEST_RUNS) + "/" + runId + "/results")))
                .andExpect(jsonPath("$[0].attachments[0].uploadedById").value(tester.id()));
        java.nio.file.Path file = storageRoot().resolve(attachmentRepository.findById(videoId).orElseThrow().getStoragePath());
        assertThat(file).exists();

        // Tester khac / Admin khong xoa duoc minh chung cua nguoi khac
        mvc.perform(as(otherTester, delete(ApiPaths.ATTACHMENTS + "/" + videoId)))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("ATTACHMENT_FORBIDDEN"))
                .andExpect(jsonPath("$.message").value("Chỉ người tải lên hoặc Project Manager của dự án được xóa minh chứng này"));
        mvc.perform(as(admin(), delete(ApiPaths.ATTACHMENTS + "/" + videoId))).andExpect(status().isForbidden());
        assertThat(file).exists();

        // PM xoa duoc moi minh chung; tep tren dia bi xoa sau khi commit
        mvc.perform(as(pm, delete(ApiPaths.ATTACHMENTS + "/" + videoId))).andExpect(status().isNoContent());
        assertThat(file).doesNotExist();
        mvc.perform(as(tester, get(ApiPaths.ATTACHMENTS + "/" + videoId))).andExpect(status().isNotFound());

        // Developer xoa duoc minh chung cua chinh minh (dinh kem qua Bug)
        long devFile = readJson(mvc.perform(as(dev, multipart(bugs(projectId) + "/" + bugId + "/attachments")
                        .file(new MockMultipartFile("file", "d.webm", "video/webm", WEBM))))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString())
                .get("attachments").get(0).get("id").asLong();
        mvc.perform(as(dev, delete(ApiPaths.ATTACHMENTS + "/" + devFile))).andExpect(status().isNoContent());
        mvc.perform(as(tester, get(bugs(projectId) + "/" + bugId))).andExpect(jsonPath("$.attachments", hasSize(0)));

        // Dot da hoan thanh: giu bang chung, ke ca PM cung khong xoa duoc
        long kept = Long.parseLong(uploadResult(tester, "chot.mp4", "video/mp4", MP4)
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString());
        var run = testRunRepository.findById(runId).orElseThrow();
        run.setStatus(com.tcm.common.enums.TestRunStatus.COMPLETED);
        testRunRepository.save(run);
        mvc.perform(as(pm, delete(ApiPaths.ATTACHMENTS + "/" + kept)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("RUN_COMPLETED"));
        mvc.perform(as(tester, get(ApiPaths.ATTACHMENTS + "/" + kept))).andExpect(status().isOk());
    }

    @org.springframework.beans.factory.annotation.Autowired
    private AttachmentRepository attachmentRepository;

    @org.springframework.beans.factory.annotation.Value("${tcm.storage.root-dir}")
    private String storageRootDir;

    private java.nio.file.Path storageRoot() {
        return java.nio.file.Path.of(storageRootDir).toAbsolutePath().normalize();
    }

    private ResultActions uploadResult(TestUser user, String fileName, String contentType, byte[] content)
            throws Exception {
        return mvc.perform(as(user, multipart(ApiPaths.ATTACHMENTS)
                .file(new MockMultipartFile("file", fileName, contentType, content))
                .param("ownerType", "TEST_RESULT")
                .param("ownerId", String.valueOf(resultId))));
    }

    private String path(String template) {
        return template.replace("{projectId}", String.valueOf(projectId));
    }
}
