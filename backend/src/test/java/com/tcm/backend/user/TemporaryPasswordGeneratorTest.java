package com.tcm.backend.user;

import org.junit.jupiter.api.RepeatedTest;
import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.Random;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TemporaryPasswordGeneratorTest {

    private final TemporaryPasswordGenerator generator = new TemporaryPasswordGenerator();

    @RepeatedTest(200)
    void matKhauTam_du10KyTu_coHoaThuongSo() {
        String p = generator.generate();
        assertTrue(p.length() >= 10, p);
        assertEquals(TemporaryPasswordGenerator.LENGTH, p.length());
        assertTrue(p.chars().anyMatch(Character::isUpperCase), p);
        assertTrue(p.chars().anyMatch(Character::isLowerCase), p);
        assertTrue(p.chars().anyMatch(Character::isDigit), p);
        assertTrue(p.chars().allMatch(c -> c < 128 && Character.isLetterOrDigit(c)), p);
    }

    @Test
    void khongDungKyTuDeNham() {
        for (int i = 0; i < 500; i++) {
            String p = generator.generate();
            assertTrue(p.chars().noneMatch(c -> "0O1lI".indexOf(c) >= 0), p);
        }
    }

    @Test
    void ngauNhienBatChapRandomYeu_vanDungLuat() {
        // Random luon tra 0 -> van phai co du 3 loai ky tu
        TemporaryPasswordGenerator weak = new TemporaryPasswordGenerator(new Random() {
            @Override
            public int nextInt(int bound) {
                return 0;
            }
        });
        String p = weak.generate();
        assertTrue(p.chars().anyMatch(Character::isUpperCase), p);
        assertTrue(p.chars().anyMatch(Character::isLowerCase), p);
        assertTrue(p.chars().anyMatch(Character::isDigit), p);
    }

    @Test
    void moiLanSinhKhacNhau() {
        Set<String> seen = new HashSet<>();
        for (int i = 0; i < 1000; i++) {
            seen.add(generator.generate());
        }
        assertEquals(1000, seen.size());
    }
}
