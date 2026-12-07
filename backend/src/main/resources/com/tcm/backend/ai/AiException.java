package com.tcm.backend.ai;

import com.tcm.backend.shared.BusinessException;
import org.springframework.http.HttpStatus;

/** NFR07: thong bao ro rang khi mat ket noi hoac AI API loi. */
public class AiException extends BusinessException {

    public AiException(String code, String message) {
        super(HttpStatus.SERVICE_UNAVAILABLE, code, message);
    }

    public static AiException network(Throwable cause) {
        return new AiException("AI_NETWORK_ERROR", "Khong ket noi duoc toi dich vu AI. Kiem tra mang va thu lai.");
    }

    public static AiException api(int status, String body) {
        return new AiException("AI_API_ERROR", "Dich vu AI tra ve loi " + status);
    }

    public static AiException badResponse(String detail) {
        return new AiException("AI_BAD_RESPONSE", "Ket qua AI khong dung dinh dang: " + detail);
    }
}
