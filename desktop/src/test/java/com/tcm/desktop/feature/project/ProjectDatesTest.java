package com.tcm.desktop.feature.project;

import org.junit.jupiter.api.Test;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class ProjectDatesTest {

    @Test
    void hienThiDdMmYyyy() {
        assertEquals("19/12/2026", ProjectDates.format(LocalDate.of(2026, 12, 19)));
        assertEquals("01/03/2027", ProjectDates.format(LocalDate.of(2027, 3, 1)));
        assertEquals("", ProjectDates.format(null));
    }

    @Test
    void nhapTayDdMmYyyy() {
        assertEquals(LocalDate.of(2026, 12, 19), ProjectDates.parse(" 19/12/2026 "));
        assertNull(ProjectDates.parse("2026-12-19"));
        assertNull(ProjectDates.parse("31/02/2026"));
        assertNull(ProjectDates.parse(""));
        assertNull(ProjectDates.parse(null));
        var c = ProjectDates.converter();
        assertEquals("01/03/2027", c.toString(LocalDate.of(2027, 3, 1)));
        assertEquals(LocalDate.of(2027, 3, 1), c.fromString("01/03/2027"));
    }
}
