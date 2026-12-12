package com.tcm.desktop.util;

import com.tcm.common.enums.AssignmentStatus;
import com.tcm.common.enums.BugStatus;
import com.tcm.common.enums.Priority;
import com.tcm.common.enums.ProjectStatus;
import com.tcm.common.enums.RequirementSource;
import com.tcm.common.enums.ReviewStatus;
import com.tcm.common.enums.Role;
import com.tcm.common.enums.Severity;
import com.tcm.common.enums.TestCaseOrigin;
import com.tcm.common.enums.TestCaseType;
import com.tcm.common.enums.TestRunStatus;
import com.tcm.common.enums.TestStatus;
import com.tcm.common.enums.TestTechnique;
import javafx.scene.control.ComboBox;
import javafx.util.StringConverter;

import java.util.Arrays;
import java.util.Objects;

/**
 * Nhan tieng Viet cho moi enum hien tren giao dien. Moi man hinh dung lop nay thay vi
 * hien ten enum (ACTIVE, TESTER...) de thong nhat cach goi ten.
 */
public final class Vi {

    private Vi() {
    }

    /** Nhan tieng Viet cua mot gia tri enum bat ky; null -> chuoi rong. */
    public static String label(Object value) {
        if (value == null) {
            return "";
        }
        if (value instanceof Role v) {
            return switch (v) {
                case ADMIN -> "Quản trị viên";
                case PROJECT_MANAGER -> "Quản lý dự án";
                case TESTER -> "Tester";
                case DEVELOPER -> "Developer";
            };
        }
        if (value instanceof ProjectStatus v) {
            return switch (v) {
                case ACTIVE -> "Hoạt động";
                case ON_HOLD -> "Tạm dừng";
                case COMPLETED -> "Hoàn thành";
                case ARCHIVED -> "Lưu trữ";
            };
        }
        if (value instanceof AssignmentStatus v) {
            return switch (v) {
                case TODO -> "Chưa làm";
                case IN_PROGRESS -> "Đang làm";
                case DONE -> "Đã xong";
            };
        }
        if (value instanceof Priority v) {
            return switch (v) {
                case LOW -> "Thấp";
                case MEDIUM -> "Trung bình";
                case HIGH -> "Cao";
                case CRITICAL -> "Khẩn cấp";
            };
        }
        if (value instanceof Severity v) {
            return switch (v) {
                case TRIVIAL -> "Rất nhẹ";
                case MINOR -> "Nhẹ";
                case MAJOR -> "Nghiêm trọng";
                case CRITICAL -> "Rất nghiêm trọng";
                case BLOCKER -> "Chặn hoạt động";
            };
        }
        if (value instanceof TestStatus v) {
            return switch (v) {
                case PASS -> "Pass";
                case FAIL -> "Fail";
                case BLOCKED -> "Blocked";
                case NOT_RUN -> "Not Run";
            };
        }
        if (value instanceof TestRunStatus v) {
            return switch (v) {
                case PLANNED -> "Kế hoạch";
                case IN_PROGRESS -> "Đang thực hiện";
                case COMPLETED -> "Hoàn thành";
            };
        }
        if (value instanceof BugStatus v) {
            return switch (v) {
                case NEW -> "Mới";
                case ASSIGNED -> "Đã phân công";
                case IN_PROGRESS -> "Đang xử lý";
                case FIXED -> "Đã sửa";
                case RETEST -> "Kiểm thử lại";
                case CLOSED -> "Đã đóng";
                case REOPENED -> "Mở lại";
            };
        }
        if (value instanceof TestTechnique v) {
            return switch (v) {
                case EQUIVALENCE_PARTITIONING -> "Phân vùng tương đương (EP)";
                case BOUNDARY_VALUE_ANALYSIS -> "Phân tích giá trị biên (BVA)";
                case DECISION_TABLE -> "Bảng quyết định";
                case STATE_TRANSITION -> "Chuyển đổi trạng thái";
            };
        }
        if (value instanceof TestCaseType v) {
            return v == TestCaseType.VALID ? "Hợp lệ" : "Không hợp lệ";
        }
        if (value instanceof TestCaseOrigin v) {
            return switch (v) {
                case MANUAL -> "Thủ công";
                case AI_GENERATED -> "AI";
                case IMPORTED -> "Excel";
            };
        }
        if (value instanceof ReviewStatus v) {
            return switch (v) {
                case PENDING -> "Chờ duyệt";
                case APPROVED -> "Đã duyệt";
                case REJECTED -> "Từ chối";
            };
        }
        if (value instanceof RequirementSource v) {
            return switch (v) {
                case MANUAL -> "Nhập tay";
                case WORD -> "Word";
                case PDF -> "PDF";
                case TXT -> "Văn bản";
            };
        }
        return String.valueOf(value);
    }

    /** Converter cho ComboBox/ChoiceBox chua enum: hien nhan tieng Viet, giu gia tri enum. */
    public static <E extends Enum<E>> StringConverter<E> converter(Class<E> type) {
        return new StringConverter<>() {
            @Override
            public String toString(E value) {
                return label(value);
            }

            @Override
            public E fromString(String text) {
                return Arrays.stream(type.getEnumConstants())
                        .filter(e -> Objects.equals(label(e), text))
                        .findFirst().orElse(null);
            }
        };
    }

    /** Converter hien thi chung (ComboBox/ChoiceBox khong cho go chu): enum -> nhan tieng Viet. */
    public static <T> StringConverter<T> labels() {
        return new StringConverter<>() {
            @Override
            public String toString(T value) {
                return label(value);
            }

            @Override
            public T fromString(String text) {
                return null;
            }
        };
    }

    /** Nap toan bo gia tri enum vao ComboBox va hien bang nhan tieng Viet. */
    public static <E extends Enum<E>> void fill(ComboBox<E> combo, Class<E> type) {
        combo.setConverter(converter(type));
        combo.getItems().setAll(type.getEnumConstants());
    }
}
