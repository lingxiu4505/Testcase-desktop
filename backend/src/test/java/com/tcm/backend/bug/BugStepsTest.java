package com.tcm.backend.bug;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class BugStepsTest {

    @Test
    void ghepDuCacPhanCoNoiDung() {
        String s = BugSteps.compose("Da dang nhap", "1. Mo gio hang\n2. Bam Thanh toan", "SP01",
                "Chuyen sang trang thanh toan", "Bao loi 500");
        assertThat(s).isEqualTo("""
                Dieu kien tien quyet:
                Da dang nhap

                Cac buoc thuc hien:
                1. Mo gio hang
                2. Bam Thanh toan

                Du lieu kiem thu:
                SP01

                Ket qua mong doi:
                Chuyen sang trang thanh toan

                Ket qua thuc te:
                Bao loi 500""");
    }

    @Test
    void boQuaPhanTrong() {
        String s = BugSteps.compose(null, "  Bam nut  ", " ", "OK", null);
        assertThat(s).isEqualTo("Cac buoc thuc hien:\nBam nut\n\nKet qua mong doi:\nOK");
    }

    @Test
    void khongCoBuoc_traNull() {
        assertThat(BugSteps.compose("x", null, "y", "z", "w")).isNull();
        assertThat(BugSteps.compose("x", "  ", "y", "z", "w")).isNull();
    }
}
