package com.tcm.backend.bug;

import com.tcm.common.enums.BugStatus;
import com.tcm.common.enums.Role;
import com.tcm.common.enums.TestStatus;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockMultipartFile;

import java.util.HashMap;
import java.util.Map;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.nullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** SRS 3.7 - vong doi Bug, quyen chuyen trang thai, tao loi tu Test Case, lich su, anh minh chung. */
class BugIntegrationTest extends Tv4TestSupport {

    /** Dau tep PNG that (8 byte chu ky + dau chunk IHDR) - upload kiem tra chu ky anh. */
    private static final byte[] PNG = {(byte) 0x89, 'P', 'N', 'G', 0x0D, 0x0A, 0x1A, 0x0A, 0, 0, 0, 0x0D};

    private TestUser pm;
    private TestUser tester;
    private TestUser dev;
    private TestUser otherDev;
    private long projectId;

    @BeforeEach
    void setUp() throws Exception {
        pm = newUser(Role.PROJECT_MANAGER);
        tester = newUser(Role.TESTER);
        dev = newUser(Role.DEVELOPER);
        otherDev = newUser(Role.DEVELOPER);
        projectId = createProject(pm);
        addMember(pm, projectId, tester);
        addMember(pm, projectId, dev);
        addMember(pm, projectId, otherDev);
    }

    // ------------------------------------------------------------ vong doi day du

    @Test
    void vongDoiDayDu_NewDenClosed_coReopen() throws Exception {
        long bugId = createBug(tester, projectId, "Nut Luu khong phan hoi", "MAJOR");
        mvc.perform(as(tester, get(bugs(projectId) + "/" + bugId)))
                .andExpect(jsonPath("$.status").value("NEW"))
                .andExpect(jsonPath("$.code").value("BUG-0001"))
                .andExpect(jsonPath("$.reporterId").value(tester.id()));

        assign(tester, projectId, bugId, dev).andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("ASSIGNED"))
                .andExpect(jsonPath("$.assigneeId").value(dev.id()));
        move(dev, projectId, bugId, BugStatus.IN_PROGRESS).andExpect(status().isOk());
        move(dev, projectId, bugId, BugStatus.FIXED).andExpect(status().isOk());
        move(tester, projectId, bugId, BugStatus.RETEST).andExpect(status().isOk());
        mvc.perform(as(tester, patch(bugs(projectId) + "/" + bugId + "/status")
                        .param("status", "REOPENED").param("comment", "Van loi tren Chrome")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("REOPENED"));
        move(dev, projectId, bugId, BugStatus.IN_PROGRESS).andExpect(status().isOk());
        move(dev, projectId, bugId, BugStatus.FIXED).andExpect(status().isOk());
        move(pm, projectId, bugId, BugStatus.RETEST).andExpect(status().isOk());
        move(tester, projectId, bugId, BugStatus.CLOSED).andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CLOSED"));

        mvc.perform(as(dev, get(bugs(projectId) + "/" + bugId + "/history")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(10)))
                .andExpect(jsonPath("$[0].fromStatus").value(nullValue()))
                .andExpect(jsonPath("$[0].toStatus").value("NEW"))
                .andExpect(jsonPath("$[1].toStatus").value("ASSIGNED"))
                .andExpect(jsonPath("$[1].changedById").value(tester.id()))
                .andExpect(jsonPath("$[5].toStatus").value("REOPENED"))
                .andExpect(jsonPath("$[5].comment").value("Van loi tren Chrome"))
                .andExpect(jsonPath("$[9].fromStatus").value("RETEST"))
                .andExpect(jsonPath("$[9].toStatus").value("CLOSED"));
    }

    // ------------------------------------------------------------ chuyen sai buoc -> 400

    @Test
    void chuyenSaiBuoc_tra400() throws Exception {
        long bugId = createBug(tester, projectId, "Sai chinh ta", "TRIVIAL");
        // NEW -> FIXED: bo qua buoc
        move(tester, projectId, bugId, BugStatus.FIXED)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_TRANSITION"));
        // NEW -> CLOSED
        move(pm, projectId, bugId, BugStatus.CLOSED)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_TRANSITION"));
        // NEW -> ASSIGNED qua API trang thai ma chua co Developer
        move(tester, projectId, bugId, BugStatus.ASSIGNED)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("ASSIGNEE_REQUIRED"));

        assign(tester, projectId, bugId, dev).andExpect(status().isOk());
        // ASSIGNED -> FIXED (chua IN_PROGRESS), ke ca dung Developer
        move(dev, projectId, bugId, BugStatus.FIXED)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_TRANSITION"));
        // ASSIGNED -> RETEST
        move(tester, projectId, bugId, BugStatus.RETEST).andExpect(status().isBadRequest());

        // trang thai khong ton tai -> 400 chu khong phai 500
        mvc.perform(as(dev, patch(bugs(projectId) + "/" + bugId + "/status").param("status", "DONE")))
                .andExpect(status().isBadRequest());
        mvc.perform(as(dev, patch(bugs(projectId) + "/" + bugId + "/status")))
                .andExpect(status().isBadRequest());
    }

    @Test
    void loiDaDong_khongMoLaiDuoc() throws Exception {
        long bugId = closedBug();
        move(tester, projectId, bugId, BugStatus.REOPENED)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_TRANSITION"));
        assign(pm, projectId, bugId, otherDev)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("BUG_CLOSED"));
    }

    // ------------------------------------------------------------ quyen chuyen trang thai -> 403

    @Test
    void chiDeveloperDuocGiao_moiChuyenInProgressVaFixed() throws Exception {
        long bugId = createBug(tester, projectId, "Loi tinh tien", "CRITICAL");
        assign(pm, projectId, bugId, dev).andExpect(status().isOk());

        move(tester, projectId, bugId, BugStatus.IN_PROGRESS)
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("BUG_FORBIDDEN"));
        move(pm, projectId, bugId, BugStatus.IN_PROGRESS).andExpect(status().isForbidden());
        move(otherDev, projectId, bugId, BugStatus.IN_PROGRESS).andExpect(status().isForbidden());
        move(admin(), projectId, bugId, BugStatus.IN_PROGRESS).andExpect(status().isForbidden());

        move(dev, projectId, bugId, BugStatus.IN_PROGRESS).andExpect(status().isOk());
        move(otherDev, projectId, bugId, BugStatus.FIXED).andExpect(status().isForbidden());
        move(dev, projectId, bugId, BugStatus.FIXED).andExpect(status().isOk());
    }

    @Test
    void developerKhongDuocRetestCloseReopen() throws Exception {
        long bugId = createBug(tester, projectId, "Loi hien thi", "MINOR");
        assign(tester, projectId, bugId, dev).andExpect(status().isOk());
        move(dev, projectId, bugId, BugStatus.IN_PROGRESS).andExpect(status().isOk());
        move(dev, projectId, bugId, BugStatus.FIXED).andExpect(status().isOk());

        move(dev, projectId, bugId, BugStatus.RETEST)
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("BUG_FORBIDDEN"));
        move(tester, projectId, bugId, BugStatus.RETEST).andExpect(status().isOk());
        move(dev, projectId, bugId, BugStatus.CLOSED).andExpect(status().isForbidden());
        move(dev, projectId, bugId, BugStatus.REOPENED).andExpect(status().isForbidden());
        move(tester, projectId, bugId, BugStatus.CLOSED).andExpect(status().isOk());
    }

    @Test
    void phanCong_chiChoDeveloperThanhVien_vaDeveloperKhongTuPhanCong() throws Exception {
        long bugId = createBug(tester, projectId, "Loi phan trang", "MAJOR");
        TestUser outsiderDev = newUser(Role.DEVELOPER);

        assign(tester, projectId, bugId, tester)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("ASSIGNEE_NOT_DEVELOPER"));
        assign(tester, projectId, bugId, outsiderDev)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("ASSIGNEE_NOT_MEMBER"));
        assign(dev, projectId, bugId, dev).andExpect(status().isForbidden());

        assign(tester, projectId, bugId, dev).andExpect(status().isOk());
        // chuyen giao: giu trang thai, ghi lich su
        assign(pm, projectId, bugId, otherDev).andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("ASSIGNED"))
                .andExpect(jsonPath("$.assigneeId").value(otherDev.id()));
        mvc.perform(as(pm, get(bugs(projectId) + "/" + bugId + "/history")))
                .andExpect(jsonPath("$", hasSize(3)))
                .andExpect(jsonPath("$[2].comment", containsString("Chuyển giao")));
        // Developer cu khong con quyen
        move(dev, projectId, bugId, BugStatus.IN_PROGRESS).andExpect(status().isForbidden());
        move(otherDev, projectId, bugId, BugStatus.IN_PROGRESS).andExpect(status().isOk());
    }

    @Test
    void quyenTheoDuAn_nguoiNgoaiBi403_loiDuAnKhacBi404() throws Exception {
        long bugId = createBug(tester, projectId, "Loi A", "MAJOR");
        TestUser outsider = newUser(Role.TESTER);
        mvc.perform(as(outsider, get(bugs(projectId)))).andExpect(status().isForbidden());
        mvc.perform(as(outsider, get(bugs(projectId) + "/" + bugId))).andExpect(status().isForbidden());
        mvc.perform(as(outsider, withJson(post(bugs(projectId)), "{\"title\":\"X\"}")))
                .andExpect(status().isForbidden());

        long otherProject = createProject(pm);
        mvc.perform(as(pm, get(bugs(otherProject) + "/" + bugId))).andExpect(status().isNotFound());
        move(pm, otherProject, bugId, BugStatus.ASSIGNED).andExpect(status().isNotFound());
    }

    // ------------------------------------------------------------ tao / sua

    @Test
    void developerKhongTaoLoi_vaTieuDeBatBuoc() throws Exception {
        mvc.perform(as(dev, withJson(post(bugs(projectId)), "{\"title\":\"Tu bao loi\"}")))
                .andExpect(status().isForbidden());
        mvc.perform(as(tester, withJson(post(bugs(projectId)), "{\"title\":\"  \"}")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));
        // mac dinh severity/priority
        mvc.perform(as(tester, withJson(post(bugs(projectId)), "{\"title\":\"Mac dinh\"}")))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.severity").value("MAJOR"))
                .andExpect(jsonPath("$.priority").value("MEDIUM"));
    }

    @Test
    void taoTuTestResultFail_tuGanTestCaseVaBuocTaiHien() throws Exception {
        long tcId = createTestCase(projectId, tester, TestStatus.FAIL, tester, null);
        long resultId = createResult(projectId, tcId, tester, TestStatus.FAIL, "Man hinh trang");

        String body = mvc.perform(as(tester, withJson(post(bugs(projectId)),
                        toJson(Map.of("testResultId", resultId, "severity", "BLOCKER")))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.testCaseId").value(tcId))
                .andExpect(jsonPath("$.testResultId").value(resultId))
                .andExpect(jsonPath("$.severity").value("BLOCKER"))
                .andExpect(jsonPath("$.title", containsString("thất bại")))
                .andExpect(jsonPath("$.stepsToReproduce", containsString("2. Nhap sai mat khau")))
                .andExpect(jsonPath("$.stepsToReproduce", containsString("Kết quả thực tế:\nMan hinh trang")))
                .andExpect(jsonPath("$.stepsToReproduce", containsString("Kết quả mong đợi")))
                .andReturn().getResponse().getContentAsString(java.nio.charset.StandardCharsets.UTF_8);
        long bugId = readJson(body).get("id").asLong();
        mvc.perform(as(dev, get(bugs(projectId) + "/" + bugId))).andExpect(status().isOk());

        // buoc tai hien nguoi dung tu nhap thi giu nguyen
        Map<String, Object> m = new HashMap<>();
        m.put("title", "Loi rieng");
        m.put("testCaseId", tcId);
        m.put("stepsToReproduce", "Buoc tu nhap");
        mvc.perform(as(tester, withJson(post(bugs(projectId)), toJson(m))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.stepsToReproduce").value("Buoc tu nhap"))
                .andExpect(jsonPath("$.testResultId").value(nullValue()));
    }

    @Test
    void taoLoi_testCaseKhongKhopHoacKhacDuAn() throws Exception {
        long tc1 = createTestCase(projectId, tester, TestStatus.FAIL, null, null);
        long tc2 = createTestCase(projectId, tester, TestStatus.FAIL, null, null);
        long resultOfTc1 = createResult(projectId, tc1, tester, TestStatus.FAIL, "x");
        mvc.perform(as(tester, withJson(post(bugs(projectId)),
                        toJson(Map.of("title", "X", "testCaseId", tc2, "testResultId", resultOfTc1)))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("TEST_RESULT_MISMATCH"));

        long otherProject = createProject(pm);
        long foreignTc = createTestCase(otherProject, pm, TestStatus.FAIL, null, null);
        mvc.perform(as(tester, withJson(post(bugs(projectId)), toJson(Map.of("title", "X", "testCaseId", foreignTc)))))
                .andExpect(status().isNotFound());
    }

    @Test
    void suaLoi_chiNguoiBaoLoiHoacPm() throws Exception {
        long bugId = createBug(tester, projectId, "Tieu de cu", "MINOR");
        TestUser tester2 = newUser(Role.TESTER);
        addMember(pm, projectId, tester2);
        String update = toJson(Map.of("title", "Tieu de moi", "description", "Mô tả", "severity", "CRITICAL"));

        mvc.perform(as(tester2, withJson(put(bugs(projectId) + "/" + bugId), update))).andExpect(status().isForbidden());
        mvc.perform(as(dev, withJson(put(bugs(projectId) + "/" + bugId), update))).andExpect(status().isForbidden());
        mvc.perform(as(tester, withJson(put(bugs(projectId) + "/" + bugId), update)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("Tieu de moi"))
                .andExpect(jsonPath("$.severity").value("CRITICAL"))
                .andExpect(jsonPath("$.priority").value("HIGH"))
                .andExpect(jsonPath("$.status").value("NEW"));
        mvc.perform(as(pm, withJson(put(bugs(projectId) + "/" + bugId), update))).andExpect(status().isOk());
    }

    // ------------------------------------------------------------ danh sach + loc

    @Test
    void danhSach_locTheoTrangThaiSeverityNguoiXuLy() throws Exception {
        long a = createBug(tester, projectId, "A", "CRITICAL");
        createBug(tester, projectId, "B", "MINOR");
        long c = createBug(tester, projectId, "C", "CRITICAL");
        assign(tester, projectId, a, dev).andExpect(status().isOk());

        mvc.perform(as(dev, get(bugs(projectId)))).andExpect(jsonPath("$", hasSize(3)))
                .andExpect(jsonPath("$[0].id").value(c));   // moi nhat truoc
        mvc.perform(as(dev, get(bugs(projectId)).param("severity", "CRITICAL"))).andExpect(jsonPath("$", hasSize(2)));
        mvc.perform(as(dev, get(bugs(projectId)).param("status", "NEW"))).andExpect(jsonPath("$", hasSize(2)));
        mvc.perform(as(dev, get(bugs(projectId)).param("status", "ASSIGNED").param("severity", "CRITICAL")))
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].id").value(a));
        mvc.perform(as(dev, get(bugs(projectId)).param("assigneeId", String.valueOf(dev.id()))))
                .andExpect(jsonPath("$", hasSize(1)));
        mvc.perform(as(dev, get(bugs(projectId)).param("severity", "HUGE"))).andExpect(status().isBadRequest());
    }

    // ------------------------------------------------------------ anh minh chung

    @Test
    void dinhKemAnh_hienTrongChiTietVaDanhSach() throws Exception {
        long bugId = createBug(tester, projectId, "Loi giao dien", "MINOR");
        MockMultipartFile png = new MockMultipartFile("file", "loi.png", "image/png", PNG);
        String body = mvc.perform(as(tester, multipart(bugs(projectId) + "/" + bugId + "/attachments").file(png)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.attachmentIds", hasSize(1)))
                .andReturn().getResponse().getContentAsString(java.nio.charset.StandardCharsets.UTF_8);
        long attachmentId = readJson(body).get("attachmentIds").get(0).asLong();

        mvc.perform(as(dev, get(bugs(projectId) + "/" + bugId)))
                .andExpect(jsonPath("$.attachmentIds[0]").value(attachmentId));
        mvc.perform(as(dev, get(bugs(projectId)))).andExpect(jsonPath("$[0].attachmentIds", hasSize(1)));

        MockMultipartFile txt = new MockMultipartFile("file", "a.txt", "text/plain", new byte[]{1});
        mvc.perform(as(tester, multipart(bugs(projectId) + "/" + bugId + "/attachments").file(txt)))
                .andExpect(status().isBadRequest());
        // gia mao: khai la image/png nhung noi dung khong phai anh (vd file zip doi duoi)
        MockMultipartFile fake = new MockMultipartFile("file", "gia.png", "image/png", new byte[]{'P', 'K', 3, 4});
        mvc.perform(as(tester, multipart(bugs(projectId) + "/" + bugId + "/attachments").file(fake)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message", containsString("không phải minh chứng hợp lệ")));
        TestUser outsider = newUser(Role.TESTER);
        mvc.perform(as(outsider, multipart(bugs(projectId) + "/" + bugId + "/attachments").file(png)))
                .andExpect(status().isForbidden());
    }

    @Test
    void xoaDuAn_xoaLuonAnhDinhKemCuaBug() throws Exception {
        long bugId = createBug(tester, projectId, "Loi co anh", "MINOR");
        MockMultipartFile png = new MockMultipartFile("file", "loi.png", "image/png", PNG);
        String body = mvc.perform(as(tester, multipart(bugs(projectId) + "/" + bugId + "/attachments").file(png)))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString(java.nio.charset.StandardCharsets.UTF_8);
        long attachmentId = readJson(body).get("attachmentIds").get(0).asLong();
        java.nio.file.Path file = java.nio.file.Path.of(tcmProperties.storage().rootDir())
                .resolve(attachmentRepository.findById(attachmentId).orElseThrow().getStoragePath());
        org.junit.jupiter.api.Assertions.assertTrue(java.nio.file.Files.exists(file));

        mvc.perform(as(admin(), org.springframework.test.web.servlet.request.MockMvcRequestBuilders
                .delete(com.tcm.common.api.ApiPaths.PROJECTS + "/" + projectId))).andExpect(status().isNoContent());

        org.junit.jupiter.api.Assertions.assertTrue(attachmentRepository.findById(attachmentId).isEmpty(),
                "dong attachments phai bi xoa theo du an");
        org.junit.jupiter.api.Assertions.assertFalse(java.nio.file.Files.exists(file), "tep anh phai bi xoa khoi dia");
    }

    @org.springframework.beans.factory.annotation.Autowired
    private com.tcm.backend.storage.AttachmentRepository attachmentRepository;

    @org.springframework.beans.factory.annotation.Autowired
    private com.tcm.backend.config.TcmProperties tcmProperties;

    private long closedBug() throws Exception {
        long bugId = createBug(tester, projectId, "Se dong", "MINOR");
        assign(tester, projectId, bugId, dev).andExpect(status().isOk());
        move(dev, projectId, bugId, BugStatus.IN_PROGRESS).andExpect(status().isOk());
        move(dev, projectId, bugId, BugStatus.FIXED).andExpect(status().isOk());
        move(tester, projectId, bugId, BugStatus.RETEST).andExpect(status().isOk());
        move(tester, projectId, bugId, BugStatus.CLOSED).andExpect(status().isOk());
        return bugId;
    }
}
