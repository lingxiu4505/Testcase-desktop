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
            errors.add("Nhập tên đợt kiểm thử");
        } else if (name.strip().length() > MAX_NAME_LENGTH) {
            errors.add("Tên đợt kiểm thử tối đa " + MAX_NAME_LENGTH + " ký tự");
        }
        if (start != null && end != null && end.isBefore(start)) {
            errors.add("Ngày kết thúc phải sau ngày bắt đầu");
        }
        if (selectedCases <= 0) {
            errors.add("Chọn ít nhất một Test Case");
        }
        return errors;
    }
}
