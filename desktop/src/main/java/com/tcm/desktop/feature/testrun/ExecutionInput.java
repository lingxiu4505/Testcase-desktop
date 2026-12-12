package com.tcm.desktop.feature.testrun;

import com.tcm.common.enums.TestStatus;
import com.tcm.desktop.api.TestRunApi;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/** Du lieu Tester nhap khi thuc thi 1 Test Case: trang thai, ket qua thuc te, ghi chu, anh minh chung. */
public record ExecutionInput(TestStatus status, String actualResult, String note, List<Path> evidence) {

    /** Gioi han kich thuoc 1 anh (khop gioi han upload cua backend). */
    public static final long MAX_IMAGE_BYTES = 20L * 1024 * 1024;

    /**
     * Danh sach loi (rong = hop le).
     *
     * @param sizes kich thuoc tung tep evidence (cung thu tu); null = khong kiem tra kich thuoc
     */
    public static List<String> validate(TestStatus status, String actualResult, List<Path> evidence, List<Long> sizes) {
        List<String> errors = new ArrayList<>();
        if (status == null) {
            errors.add("Chọn trạng thái: Pass, Fail, Blocked hoặc Not Run");
        }
        if (status == TestStatus.FAIL && (actualResult == null || actualResult.isBlank())) {
            errors.add("Nhập kết quả thực tế khi Test Case bị Fail");
        }
        for (int i = 0; i < evidence.size(); i++) {
            Path p = evidence.get(i);
            String name = p.getFileName().toString();
            if (TestRunApi.imageContentType(name).equals("application/octet-stream")) {
                errors.add("'" + name + "' không phải ảnh PNG/JPEG/GIF/WEBP");
            } else if (sizes != null && i < sizes.size() && sizes.get(i) != null && sizes.get(i) > MAX_IMAGE_BYTES) {
                errors.add("'" + name + "' vượt quá 20MB");
            }
        }
        return errors;
    }
}
