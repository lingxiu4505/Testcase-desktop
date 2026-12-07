package com.tcm.desktop.feature.auth;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

/**
 * Kiem tra form dang ky phia desktop (bao loi som, khong can goi server).
 * Quy tac khop voi RegisterForm o backend - backend van kiem tra lai.
 */
public final class RegisterValidator {

    private static final Pattern USERNAME = Pattern.compile("^[A-Za-z0-9._-]{3,50}$");
    private static final Pattern EMAIL = Pattern.compile("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$");

    private RegisterValidator() {
    }

    /** @return danh sach loi; rong = hop le. */
    public static List<String> validate(String username, String email, String fullName,
                                        String password, String confirmPassword) {
        List<String> errors = new ArrayList<>();
        String u = trim(username);
        if (u.isEmpty()) {
            errors.add("Ten dang nhap khong duoc de trong");
        } else if (!USERNAME.matcher(u).matches()) {
            errors.add("Ten dang nhap dai 3-50 ky tu, chi gom chu, so, '.', '_' hoac '-'");
        }
        String e = trim(email);
        if (e.isEmpty()) {
            errors.add("Email khong duoc de trong");
        } else if (e.length() > 120 || !EMAIL.matcher(e).matches()) {
            errors.add("Email khong hop le");
        }
        String name = trim(fullName);
        if (name.isEmpty()) {
            errors.add("Ho ten khong duoc de trong");
        } else if (name.length() > 120) {
            errors.add("Ho ten toi da 120 ky tu");
        }
        errors.addAll(validateNewPassword(password, confirmPassword));
        return errors;
    }

    /** Dung chung cho dang ky va doi mat khau. */
    public static List<String> validateNewPassword(String password, String confirmPassword) {
        List<String> errors = new ArrayList<>();
        String p = password == null ? "" : password;
        if (p.length() < 6 || p.length() > 72) {
            errors.add("Mat khau dai 6-72 ky tu");
        }
        if (!p.equals(confirmPassword == null ? "" : confirmPassword)) {
            errors.add("Mat khau nhap lai khong khop");
        }
        return errors;
    }

    private static String trim(String s) {
        return s == null ? "" : s.trim();
    }
}
