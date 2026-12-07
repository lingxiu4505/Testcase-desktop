package com.tcm.desktop.feature.bug;

import com.tcm.common.dto.BugDto;
import com.tcm.common.enums.BugStatus;
import com.tcm.common.enums.Priority;
import com.tcm.common.enums.Severity;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class BugFilterTest {

    private static BugDto bug(String code, String title, Severity sev, BugStatus status, Long assignee) {
        return new BugDto(1L, 1L, code, title, null, null, sev, Priority.MEDIUM, status, null, null, 9L, assignee,
                List.of());
    }

    private final List<BugDto> bugs = List.of(
            bug("BUG-0001", "Dang nhap that bai", Severity.CRITICAL, BugStatus.NEW, null),
            bug("BUG-0002", "Sai chinh ta trang chu", Severity.TRIVIAL, BugStatus.ASSIGNED, 5L),
            bug("BUG-0003", "Thanh toan loi 500", Severity.CRITICAL, BugStatus.IN_PROGRESS, 5L),
            bug("BUG-0004", "Gio hang trong", Severity.MAJOR, BugStatus.CLOSED, 6L));

    private long count(BugFilter f) {
        return bugs.stream().filter(f).count();
    }

    @Test
    void khongLoc_layTatCa() {
        assertEquals(4, count(BugFilter.ALL));
        assertEquals(4, count(new BugFilter(null, null, null, "   ")));
    }

    @Test
    void locTheoTungTieuChi() {
        assertEquals(1, count(new BugFilter(BugStatus.NEW, null, null, null)));
        assertEquals(2, count(new BugFilter(null, Severity.CRITICAL, null, null)));
        assertEquals(2, count(new BugFilter(null, null, 5L, null)));
        assertEquals(1, count(new BugFilter(BugStatus.IN_PROGRESS, Severity.CRITICAL, 5L, null)));
        assertEquals(0, count(new BugFilter(BugStatus.CLOSED, Severity.CRITICAL, null, null)));
    }

    @Test
    void timTheoMaHoacTieuDe_khongPhanBietHoaThuong() {
        assertEquals(1, count(new BugFilter(null, null, null, "bug-0003")));
        assertEquals(1, count(new BugFilter(null, null, null, "THANH TOAN")));
        assertEquals(2, count(new BugFilter(null, null, null, "TR")));   // "trang chu", "trong"
        assertEquals(1, count(new BugFilter(null, Severity.TRIVIAL, null, "tr")));
    }

    @Test
    void nullAnToan() {
        assertFalse(BugFilter.ALL.test(null));
        assertTrue(BugFilter.ALL.test(bug(null, null, null, null, null)));
        assertFalse(new BugFilter(null, null, null, "x").test(bug(null, null, null, null, null)));
    }
}
