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
        return api(status, body, null);
    }

    /** Thong bao than thien theo ma loi cua nha cung cap AI (khong lo noi dung body ra ngoai). */
    public static AiException api(int status, String body, String model) {
        String message = switch (status) {
            case 429 -> "Đã vượt giới hạn số lần gọi AI. Vui lòng đợi ít phút rồi thử lại.";
            case 500, 502, 503, 504 -> "Dịch vụ AI đang quá tải hoặc tạm gián đoạn (lỗi " + status
                    + "). Hệ thống đã thử lại nhưng chưa được, vui lòng thử lại sau ít phút.";
            case 401, 403 -> "API key của dịch vụ AI không hợp lệ hoặc không có quyền (lỗi " + status + ").";
            case 404 -> "Model AI" + (model == null ? "" : " '" + model + "'")
                    + " không tồn tại hoặc đã ngừng hỗ trợ. Kiểm tra cấu hình GEMINI_MODEL / OPENAI_MODEL.";
            default -> "Dịch vụ AI trả về lỗi " + status;
        };
        return new AiException("AI_API_ERROR", message);
    }

    public static AiException badResponse(String detail) {
        return new AiException("AI_BAD_RESPONSE", "Kết quả AI không đúng định dạng: " + detail);
    }
}
