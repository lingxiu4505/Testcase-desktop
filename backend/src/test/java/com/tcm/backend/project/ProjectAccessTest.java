package com.tcm.backend.project;

import com.tcm.backend.shared.BusinessException;
import com.tcm.backend.user.User;
import com.tcm.common.enums.Role;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/** Unit test quy tac quyen theo du an (khong can Spring context). */
class ProjectAccessTest {

    private static final long PROJECT_ID = 10L;

    private final ProjectRepository repo = mock(ProjectRepository.class);
    private final ProjectAccess access = new ProjectAccess(repo);
    private User owner;
    private Project project;

    @BeforeEach
    void setUp() {
        owner = user(1L, Role.PROJECT_MANAGER);
        project = new Project();
        ReflectionTestUtils.setField(project, "id", PROJECT_ID);
        project.setOwner(owner);
        when(repo.findById(PROJECT_ID)).thenReturn(Optional.of(project));
    }

    @AfterEach
    void clear() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void admin_xemVaQuanLyMoiDuAn() {
        loginAs(user(99L, Role.ADMIN));
        assertThat(access.check(PROJECT_ID)).isSameAs(project);
        assertThat(access.checkManage(PROJECT_ID)).isSameAs(project);
        assertThat(access.checkOwner(PROJECT_ID)).isSameAs(project);
        assertThat(access.canView(PROJECT_ID)).isTrue();
    }

    @Test
    void nguoiNgoai_bi403() {
        User outsider = user(5L, Role.TESTER);
        loginAs(outsider);
        when(repo.isOwnerOrMember(PROJECT_ID, 5L)).thenReturn(false);
        assertForbidden(() -> access.check(PROJECT_ID));
        assertThat(access.canView(PROJECT_ID)).isFalse();
    }

    @Test
    void thanhVienTester_xemDuocNhungKhongQuanLyDuoc() {
        loginAs(user(5L, Role.TESTER));
        when(repo.isOwnerOrMember(PROJECT_ID, 5L)).thenReturn(true);
        assertThat(access.check(PROJECT_ID)).isSameAs(project);
        assertForbidden(() -> access.checkManage(PROJECT_ID));
        assertForbidden(() -> access.checkOwner(PROJECT_ID));
    }

    @Test
    void pmThanhVien_quanLyDuocNhungKhongXoaDuoc() {
        loginAs(user(6L, Role.PROJECT_MANAGER));
        when(repo.isOwnerOrMember(PROJECT_ID, 6L)).thenReturn(true);
        assertThat(access.checkManage(PROJECT_ID)).isSameAs(project);
        assertForbidden(() -> access.checkOwner(PROJECT_ID));
    }

    @Test
    void chuDuAn_xoaDuoc() {
        loginAs(owner);
        assertThat(access.checkOwner(PROJECT_ID)).isSameAs(project);
    }

    @Test
    void duAnKhongTonTai_bi404() {
        loginAs(owner);
        when(repo.findById(404L)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> access.check(404L))
                .isInstanceOf(BusinessException.class)
                .extracting("status").isEqualTo(HttpStatus.NOT_FOUND);
    }

    private static void assertForbidden(org.assertj.core.api.ThrowableAssert.ThrowingCallable call) {
        assertThatThrownBy(call)
                .isInstanceOf(BusinessException.class)
                .extracting("status").isEqualTo(HttpStatus.FORBIDDEN);
    }

    private static User user(long id, Role role) {
        User u = new User();
        ReflectionTestUtils.setField(u, "id", id);
        u.setUsername("u" + id);
        u.setRole(role);
        return u;
    }

    private static void loginAs(User u) {
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(u, null, u.getAuthorities()));
    }
}
