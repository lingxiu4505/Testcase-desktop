package com.tcm.desktop.feature.bug;

import com.tcm.common.dto.BugDto;
import com.tcm.common.enums.BugStatus;
import com.tcm.common.enums.Severity;

import java.util.Locale;
import java.util.Objects;
import java.util.function.Predicate;

/**
 * Bo loc danh sach Bug tren desktop. Moi tieu chi null/rong = bo qua.
 *
 * @param status     trang thai can xem
 * @param severity   muc do nghiem trong
 * @param assigneeId chi loi giao cho nguoi nay (vd. "Loi cua toi")
 * @param text       tim theo ma hoac tieu de (khong phan biet hoa thuong)
 */
public record BugFilter(BugStatus status, Severity severity, Long assigneeId, String text) implements Predicate<BugDto> {

    public static final BugFilter ALL = new BugFilter(null, null, null, null);

    @Override
    public boolean test(BugDto b) {
        if (b == null) {
            return false;
        }
        if (status != null && b.status() != status) {
            return false;
        }
        if (severity != null && b.severity() != severity) {
            return false;
        }
        if (assigneeId != null && !Objects.equals(b.assigneeId(), assigneeId)) {
            return false;
        }
        String q = text == null ? "" : text.strip().toLowerCase(Locale.ROOT);
        return q.isEmpty() || contains(b.code(), q) || contains(b.title(), q);
    }

    private static boolean contains(String value, String q) {
        return value != null && value.toLowerCase(Locale.ROOT).contains(q);
    }
}
