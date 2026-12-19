package com.tcm.backend.user;

import com.tcm.backend.shared.BusinessException;
import com.tcm.common.dto.CreateUserRequest;
import com.tcm.common.enums.Role;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.crypto.password.PasswordEncoder;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class UserServiceTest {

    @Test
    void taoTaiKhoanDongThoi_viPhamUnique_tra400ThayVi500() {
        UserRepository repo = mock(UserRepository.class);
        PasswordEncoder encoder = mock(PasswordEncoder.class);
        when(encoder.encode(anyString())).thenReturn("hash");
        when(repo.existsByUsernameIgnoreCase(anyString())).thenReturn(false);
        when(repo.existsByEmailIgnoreCase(anyString())).thenReturn(false);
        // request khac vua chen cung ten giua luc kiem tra va luu
        when(repo.save(any())).thenThrow(new DataIntegrityViolationException("Duplicate entry"));
        UserService service = new UserService(repo, encoder, new TemporaryPasswordGenerator());

        assertThatThrownBy(() -> service.create(new CreateUserRequest("an", "an@x.vn", "An", Role.TESTER)))
                .isInstanceOf(BusinessException.class)
                .hasFieldOrPropertyWithValue("code", "ACCOUNT_TAKEN");
    }
}
