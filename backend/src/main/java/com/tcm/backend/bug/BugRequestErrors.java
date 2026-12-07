package com.tcm.backend.bug;

import com.tcm.backend.report.ReportController;
import com.tcm.common.api.ApiError;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.multipart.support.MissingServletRequestPartException;

import java.time.Instant;
import java.util.List;

/**
 * Tham so request sai (vd. ?status=ABC, thieu developerId) -> 400 thay vi 500 cho cac API cua TV4.
 * Chi ap dung cho BugController/ReportController de khong anh huong mang khac.
 * De xuat: chuyen 2 handler nay vao shared/GlobalExceptionHandler de dung chung.
 */
@Order(Ordered.HIGHEST_PRECEDENCE)
@RestControllerAdvice(assignableTypes = {BugController.class, ReportController.class})
public class BugRequestErrors {

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<ApiError> handleTypeMismatch(MethodArgumentTypeMismatchException ex) {
        return badRequest("Gia tri tham so '" + ex.getName() + "' khong hop le: " + ex.getValue());
    }

    @ExceptionHandler({MissingServletRequestParameterException.class, MissingServletRequestPartException.class})
    public ResponseEntity<ApiError> handleMissing(Exception ex) {
        String name = ex instanceof MissingServletRequestParameterException p ? p.getParameterName()
                : ((MissingServletRequestPartException) ex).getRequestPartName();
        return badRequest("Thieu tham so '" + name + "'");
    }

    private static ResponseEntity<ApiError> badRequest(String message) {
        return ResponseEntity.badRequest().body(new ApiError(Instant.now(), HttpStatus.BAD_REQUEST.value(),
                "VALIDATION_ERROR", message, List.of()));
    }
}
