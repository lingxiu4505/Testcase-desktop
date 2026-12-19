package com.tcm.backend.user;

import org.springframework.stereotype.Component;

import java.security.SecureRandom;
import java.util.random.RandomGenerator;

/**
 * Sinh mat khau tam ngau nhien (SRS 3.1, NFR03): dai {@value #LENGTH} ky tu, luon co it nhat
 * 1 chu hoa, 1 chu thuong, 1 chu so. Bo cac ky tu de nham khi doc/chep tay (0/O, 1/l/I).
 */
@Component
public class TemporaryPasswordGenerator {

    public static final int LENGTH = 12;

    static final String UPPER = "ABCDEFGHJKLMNPQRSTUVWXYZ";
    static final String LOWER = "abcdefghijkmnopqrstuvwxyz";
    static final String DIGITS = "23456789";
    private static final String ALL = UPPER + LOWER + DIGITS;

    private final RandomGenerator random;

    public TemporaryPasswordGenerator() {
        this(new SecureRandom());
    }

    TemporaryPasswordGenerator(RandomGenerator random) {
        this.random = random;
    }

    public String generate() {
        char[] chars = new char[LENGTH];
        chars[0] = pick(UPPER);
        chars[1] = pick(LOWER);
        chars[2] = pick(DIGITS);
        for (int i = 3; i < LENGTH; i++) {
            chars[i] = pick(ALL);
        }
        // tron (Fisher-Yates) de vi tri chu hoa/thuong/so khong co dinh
        for (int i = LENGTH - 1; i > 0; i--) {
            int j = random.nextInt(i + 1);
            char tmp = chars[i];
            chars[i] = chars[j];
            chars[j] = tmp;
        }
        return new String(chars);
    }

    private char pick(String alphabet) {
        return alphabet.charAt(random.nextInt(alphabet.length()));
    }
}
