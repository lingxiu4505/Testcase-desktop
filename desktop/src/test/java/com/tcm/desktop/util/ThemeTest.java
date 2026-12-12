package com.tcm.desktop.util;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class ThemeTest {

    @Test
    void viButton_doiChuMacDinhSangTiengViet() {
        assertEquals("Hủy", Theme.viButton("Cancel"));
        assertEquals("Đóng", Theme.viButton("Close"));
        assertEquals("Có", Theme.viButton("Yes"));
        assertEquals("Không", Theme.viButton("No"));
    }

    @Test
    void viButton_giuNguyenChuDaTuDat() {
        assertEquals("OK", Theme.viButton("OK"));
        assertEquals("Lưu", Theme.viButton("Lưu"));
        assertNull(Theme.viButton(null));
    }
}
