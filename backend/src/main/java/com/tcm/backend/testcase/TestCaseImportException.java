package com.tcm.backend.testcase;

import com.tcm.backend.shared.BusinessException;
import lombok.Getter;
import org.springframework.http.HttpStatus;

import java.util.List;

/** Import Excel co dong loi: khong luu dong nao, tra ve danh sach loi theo dong (ApiError.details). */
@Getter
public class TestCaseImportException extends BusinessException {

    private final List<String> errors;

    public TestCaseImportException(List<String> errors) {
        super(HttpStatus.BAD_REQUEST, "IMPORT_INVALID_ROWS",
                "File Excel co " + errors.size() + " loi - chua luu Test Case nao. Sua file roi import lai.");
        this.errors = List.copyOf(errors);
    }
}
