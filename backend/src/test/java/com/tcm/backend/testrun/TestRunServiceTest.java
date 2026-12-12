package com.tcm.backend.testrun;

import com.tcm.backend.project.Project;
import com.tcm.backend.project.ProjectAccess;
import com.tcm.backend.shared.BusinessException;
import com.tcm.backend.storage.AttachmentRepository;
import com.tcm.backend.testcase.TestCase;
import com.tcm.backend.testcase.TestCaseService;
import com.tcm.backend.user.User;
import com.tcm.common.dto.TestResultDto;
import com.tcm.common.enums.Role;
import com.tcm.common.enums.TestRunStatus;
import com.tcm.common.enums.TestStatus;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicLong;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** Unit test TestRunService.record: nhap ket qua, dong bo Test Case, giu lich su khi thuc thi lai. */
class TestRunServiceTest {

    private final TestRunRepository runRepo = mock(TestRunRepository.class);
    private final TestResultRepository resultRepo = mock(TestResultRepository.class);
    private final AttachmentRepository attachmentRepo = mock(AttachmentRepository.class);
    private final ProjectAccess projectAccess = mock(ProjectAccess.class);
    private final TestCaseService testCaseService = mock(TestCaseService.class);
    private final AtomicLong ids = new AtomicLong(100);

    private TestRunService service;
    private User tester;
    private TestRun run;
    private TestCase testCase;

    @BeforeEach
    void setUp() {
        service = new TestRunService(runRepo, resultRepo, attachmentRepo, projectAccess, testCaseService,
                mock(com.tcm.backend.storage.FileStorageService.class));
        tester = withId(new User(), 5L);
        tester.setRole(Role.TESTER);
        SecurityContextHolder.getContext()
                .setAuthentication(new UsernamePasswordAuthenticationToken(tester, null, List.of()));

        Project project = withId(new Project(), 1L);
        run = withId(new TestRun(), 10L);
        run.setProject(project);
        testCase = withId(new TestCase(), 20L);
        testCase.setProject(project);
        when(resultRepo.save(any())).thenAnswer(inv -> {
            TestResult r = inv.getArgument(0);
            if (r.getId() == null) {
                withId(r, ids.incrementAndGet());
            }
            return r;
        });
    }

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void lanDau_ghiVaoDongCoSan_dongBoTestCase_vaBatDauDot() {
        TestResult pending = result(30L);
        when(resultRepo.findById(30L)).thenReturn(Optional.of(pending));

        TestResultDto dto = service.record(1L, 30L, TestStatus.PASS, "  Vao trang chu  ", " ");

        assertThat(dto.id()).isEqualTo(30L);
        assertThat(dto.status()).isEqualTo(TestStatus.PASS);
        assertThat(dto.actualResult()).isEqualTo("Vao trang chu");
        assertThat(dto.note()).isNull();
        assertThat(dto.testerId()).isEqualTo(5L);
        assertThat(dto.executedAt()).isNotNull();
        assertThat(dto.attachmentIds()).isEmpty();
        assertThat(testCase.getStatus()).isEqualTo(TestStatus.PASS);
        assertThat(testCase.getActualResult()).isEqualTo("Vao trang chu");
        assertThat(run.getStatus()).isEqualTo(TestRunStatus.IN_PROGRESS);
        assertThat(run.getStartDate()).isEqualTo(LocalDate.now());
        verify(testCaseService).checkEdit(1L);
    }

    @Test
    void thucThiLai_taoDongMoi_giuKetQuaCu() {
        TestResult done = result(30L);
        done.setStatus(TestStatus.FAIL);
        done.setActualResult("Loi 500");
        done.setExecutedAt(Instant.parse("2026-01-01T00:00:00Z"));
        run.setStatus(TestRunStatus.IN_PROGRESS);
        when(resultRepo.findById(30L)).thenReturn(Optional.of(done));

        TestResultDto dto = service.record(1L, 30L, TestStatus.PASS, "Đã sửa", "re-test");

        assertThat(dto.id()).isNotEqualTo(30L);
        assertThat(dto.testRunId()).isEqualTo(10L);
        assertThat(dto.testCaseId()).isEqualTo(20L);
        assertThat(dto.status()).isEqualTo(TestStatus.PASS);
        // ket qua cu (Bug co the dang tro toi) khong bi ghi de
        assertThat(done.getStatus()).isEqualTo(TestStatus.FAIL);
        assertThat(done.getActualResult()).isEqualTo("Loi 500");
        ArgumentCaptor<TestResult> saved = ArgumentCaptor.forClass(TestResult.class);
        verify(resultRepo).save(saved.capture());
        assertThat(saved.getValue()).isNotSameAs(done);
        assertThat(testCase.getStatus()).isEqualTo(TestStatus.PASS);
    }

    @Test
    void failMaKhongNhapKetQuaThucTe_bao400() {
        when(resultRepo.findById(30L)).thenReturn(Optional.of(result(30L)));

        assertThatThrownBy(() -> service.record(1L, 30L, TestStatus.FAIL, "  ", null))
                .isInstanceOf(BusinessException.class)
                .extracting("status").isEqualTo(HttpStatus.BAD_REQUEST);
        verify(resultRepo, never()).save(any());
    }

    @Test
    void thieuTrangThai_bao400() {
        when(resultRepo.findById(30L)).thenReturn(Optional.of(result(30L)));

        assertThatThrownBy(() -> service.record(1L, 30L, null, "x", null))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("Chọn trạng thái");
    }

    @Test
    void dotDaHoanThanh_khongNhanKetQua() {
        run.setStatus(TestRunStatus.COMPLETED);
        when(resultRepo.findById(30L)).thenReturn(Optional.of(result(30L)));

        assertThatThrownBy(() -> service.record(1L, 30L, TestStatus.PASS, null, null))
                .isInstanceOf(BusinessException.class)
                .extracting("code").isEqualTo("RUN_COMPLETED");
        assertThat(testCase.getStatus()).isEqualTo(TestStatus.NOT_RUN);
    }

    @Test
    void ketQuaCuaDuAnKhac_bao404() {
        when(resultRepo.findById(30L)).thenReturn(Optional.of(result(30L)));

        assertThatThrownBy(() -> service.record(2L, 30L, TestStatus.PASS, null, null))
                .isInstanceOf(BusinessException.class)
                .extracting("status").isEqualTo(HttpStatus.NOT_FOUND);
    }

    @Test
    void khongCoQuyenSua_khongGhiGi() {
        when(testCaseService.checkEdit(1L)).thenThrow(new BusinessException(HttpStatus.FORBIDDEN, "X", "cam"));

        assertThatThrownBy(() -> service.record(1L, 30L, TestStatus.PASS, null, null))
                .isInstanceOf(BusinessException.class);
        verify(resultRepo, never()).findById(any());
    }

    private TestResult result(Long id) {
        TestResult r = withId(new TestResult(), id);
        r.setTestRun(run);
        r.setTestCase(testCase);
        return r;
    }

    private static <T> T withId(T entity, Long id) {
        ReflectionTestUtils.setField(entity, "id", id);
        return entity;
    }
}
