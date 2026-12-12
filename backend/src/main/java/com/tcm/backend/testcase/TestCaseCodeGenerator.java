package com.tcm.backend.testcase;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/**
 * Sinh ma TC-0001, TC-0002... an toan khi nhieu nguoi tao dong thoi:
 * khoa dong bo dem cua du an (FOR UPDATE) den khi transaction tao Test Case ket thuc.
 * Bo dem khong lui khi xoa -> khong cap lai ma da dung; bo qua ma nguoi dung tu nhap trung.
 */
@Component
@RequiredArgsConstructor
public class TestCaseCodeGenerator {

    static final String PREFIX = "TC-";

    private final TestCaseSequenceRepository sequenceRepository;
    private final TestCaseRepository testCaseRepository;

    /** Phai goi ben trong transaction tao Test Case (MANDATORY) de khoa giu den luc commit. */
    @Transactional(propagation = Propagation.MANDATORY)
    public String next(Long projectId) {
        // Duong thuong: dong da co -> khoa ghi ngay (khong lay khoa chia se truoc, tranh deadlock tren MySQL)
        TestCaseSequence seq = sequenceRepository.findForUpdate(projectId).orElseGet(() -> {
            sequenceRepository.insertIfAbsent(projectId, testCaseRepository.countByProjectId(projectId) + 1);
            return sequenceRepository.findForUpdate(projectId)
                    .orElseThrow(() -> new IllegalStateException("Không tạo được bộ đếm mã Test Case"));
        });
        String code;
        do {
            code = format(seq.getNextValue());
            seq.setNextValue(seq.getNextValue() + 1);
        } while (testCaseRepository.existsByProjectIdAndCode(projectId, code));
        return code;
    }

    static String format(long n) {
        return PREFIX + "%04d".formatted(n);
    }
}
