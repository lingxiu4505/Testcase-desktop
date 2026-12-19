package com.tcm.desktop.feature.auth;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

/**
 * Kiem tra form tai khoan phia desktop (bao loi som, khong can goi server):
 * Admin tao tai khoan, doi mat khau. Quy tac khop voi CreateUserForm / PasswordForm o backend -
 * backend van kiem tra lai.
 */
public final class AccountValidator {

    private static final Pattern USERNAME = Pattern.compile("^[A-Za-z0-9._-]{3,50}$");
    private static final Pattern EMAIL = Pattern.compile("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$");

    private AccountValidator() {
    }

    /** Form "Tạo tài khoản" cua Admin (mat khau tam do he thong sinh). @return danh sach loi; rong = hop le. */
    public static List<String> validateNewAccount(String username, String email, String fullName, Object role) {
        List<String> errors = new ArrayList<>();
        String u = trim(username);
        if (u.isEmpty()) {
            errors.add("Tên đăng nhập không được để trống");
        } else if (!USERNAME.matcher(u).matches()) {
            errors.add("Tên đăng nhập dài 3-50 ký tự, chỉ gồm chữ, số, '.', '_' hoặc '-'");
        }
        String e = trim(email);
        if (e.isEmpty()) {
            errors.add("Email không được để trống");
        } else if (e.length() > 120 || !EMAIL.matcher(e).matches()) {
            errors.add("Email không hợp lệ");
        }
        String name = trim(fullName);
        if (name.isEmpty()) {
            errors.add("Họ tên không được để trống");
        } else if (name.length() > 120) {
            errors.add("Họ tên tối đa 120 ký tự");
        }
        if (role == null) {
            errors.add("Chưa chọn vai trò");
        }
        return errors;
    }

    /** Dung chung cho doi mat khau tu nguyen (Thong tin ca nhan) va bat buoc (mat khau tam). */
    public static List<String> validateNewPassword(String password, String confirmPassword) {
        List<String> errors = new ArrayList<>();
        String p = password == null ? "" : password;
        if (p.length() < 6 || p.length() > 72) {
            errors.add("Mật khẩu dài 6-72 ký tự");
        }
        if (!p.equals(confirmPassword == null ? "" : confirmPassword)) {
            errors.add("Mật khẩu nhập lại không khớp");
        }
        return errors;
    }

    private static String trim(String s) {
        return s == null ? "" : s.trim();
    }
}
