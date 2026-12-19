package com.tcm.backend.user;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface UserRepository extends JpaRepository<User, Long> {
    /** Dung cho JWT: subject la username da luu trong DB. */
    Optional<User> findByUsername(String username);

    /** Ten dang nhap so trung khong phan biet hoa thuong (dang nhap, tao tai khoan). */
    Optional<User> findFirstByUsernameIgnoreCaseOrderByIdAsc(String username);

    boolean existsByUsernameIgnoreCase(String username);

    boolean existsByEmailIgnoreCase(String email);

    boolean existsByEmail(String email);

    boolean existsByEmailAndIdNot(String email, Long id);
}
