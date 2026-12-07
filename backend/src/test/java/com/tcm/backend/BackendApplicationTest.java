package com.tcm.backend;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

/** Khoi dong toan bo context: Flyway chay migration + Hibernate validate schema khop entity. */
@SpringBootTest
@ActiveProfiles("test")
class BackendApplicationTest {

    @Test
    void contextLoads() {
    }
}
