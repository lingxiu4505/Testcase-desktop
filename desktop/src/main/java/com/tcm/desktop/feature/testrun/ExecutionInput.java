package com.tcm.desktop.feature.testrun;

import com.tcm.common.enums.TestStatus;
import com.tcm.common.dto.AttachmentDto;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/** Du lieu Tester nhap khi thuc thi 1 Test Case: trang thai, ket qua thuc te, ghi chu, minh chung (anh / video). */
public record ExecutionInput(TestStatus status, String actualResult, String note, List<Path> evidence) {

    /** Gioi han kich thuoc 1 anh / 1 video (khop gioi han upload cua backend). */
    public static final long MAX_IMAGE_BYTES = AttachmentDto.MAX_IMAGE_BYTES;
    public static final long MAX_VIDEO_BYTES = AttachmentDto.MAX_VIDEO_BYTES;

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
            Long size = sizes != null && i < sizes.size() ? sizes.get(i) : null;
            String error = EvidenceFiles.validate(evidence.get(i).getFileName().toString(), size);
            if (error != null) {
                errors.add(error);
            }
        }
        return errors;
    }
}
