package com.tcm.desktop.feature.testrun;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/** Kiem tra form tao dot kiem thu (backend van kiem tra lai). */
public final class RunForm {

    public static final int MAX_NAME_LENGTH = 200;

    private RunForm() {
    }

    public static List<String> validate(String name, LocalDate start, LocalDate end, int selectedCases) {
        List<String> errors = new ArrayList<>();
        if (name == null || name.isBlank()) {
            errors.add("Nhap ten dot kiem thu");
        } else if (name.strip().length() > MAX_NAME_LENGTH) {
            errors.add("Ten dot kiem thu toi da " + MAX_NAME_LENGTH + " ky tu");
        }
        if (start != null && end != null && end.isBefore(start)) {
            errors.add("Ngay ket thuc phai sau ngay bat dau");
        }
        if (selectedCases <= 0) {
            errors.add("Chon it nhat mot Test Case");
        }
        return errors;
    }
}
