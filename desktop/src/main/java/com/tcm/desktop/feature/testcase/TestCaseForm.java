package com.tcm.desktop.feature.testcase;

import java.util.ArrayList;
import java.util.List;

/** Kiem tra form them/sua Test Case truoc khi gui (backend van kiem tra lai). */
public final class TestCaseForm {

    public static final int MAX_CODE_LENGTH = 30;
    public static final int MAX_NAME_LENGTH = 255;

    private TestCaseForm() {
    }

    /** Danh sach loi (rong = hop le). Ma de trong = he thong tu sinh. */
    public static List<String> validate(String code, String name, String steps, String expectedResult) {
        List<String> errors = new ArrayList<>();
        if (code != null && code.strip().length() > MAX_CODE_LENGTH) {
            errors.add("Ma Test Case toi da " + MAX_CODE_LENGTH + " ky tu");
        }
        if (isBlank(name)) {
            errors.add("Nhap ten Test Case");
        } else if (name.strip().length() > MAX_NAME_LENGTH) {
            errors.add("Ten Test Case toi da " + MAX_NAME_LENGTH + " ky tu");
        }
        if (isBlank(steps)) {
            errors.add("Nhap cac buoc kiem thu");
        }
        if (isBlank(expectedResult)) {
            errors.add("Nhap ket qua mong doi");
        }
        return errors;
    }

    /** Chuoi rong/khoang trang -> null, nguoc lai cat khoang trang 2 dau. */
    public static String clean(String s) {
        return isBlank(s) ? null : s.strip();
    }

    private static boolean isBlank(String s) {
        return s == null || s.isBlank();
    }
}
