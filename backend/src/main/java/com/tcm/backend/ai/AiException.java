package com.tcm.backend.ai;

import com.tcm.backend.shared.BusinessException;
import org.springframework.http.HttpStatus;

/** NFR07: thong bao ro rang khi mat ket noi hoac AI API loi. */
public class AiException extends BusinessException {

    public AiException(String code, String message) {
        super(HttpStatus.SERVICE_UNAVAILABLE, code, message);
    }

    public static AiException network(Throwable cause) {
        return new AiException("AI_NETWORK_ERROR", "Không kết nối được tới dịch vụ AI. Kiểm tra mạng và thử lại.");
    }

    public static AiException api(int status, String body) {
        return new AiException("AI_API_ERROR", "Dịch vụ AI trả về lỗi " + status);
    }

    public static AiException badResponse(String detail) {
        return new AiException("AI_BAD_RESPONSE", "Kết quả AI không đúng định dạng: " + detail);
    }
}
