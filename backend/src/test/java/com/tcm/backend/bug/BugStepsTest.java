package com.tcm.backend.bug;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class BugStepsTest {

    @Test
    void ghepDuCacPhanCoNoiDung() {
        String s = BugSteps.compose("Da dang nhap", "1. Mo gio hang\n2. Bam Thanh toan", "SP01",
                "Chuyen sang trang thanh toan", "Bao loi 500");
        assertThat(s).isEqualTo("""
                Điều kiện tiên quyết:
                Da dang nhap

                Các bước thực hiện:
                1. Mo gio hang
                2. Bam Thanh toan

                Dữ liệu kiểm thử:
                SP01

                Kết quả mong đợi:
                Chuyen sang trang thanh toan

                Kết quả thực tế:
                Bao loi 500""");
    }

    @Test
    void boQuaPhanTrong() {
        String s = BugSteps.compose(null, "  Bam nut  ", " ", "OK", null);
        assertThat(s).isEqualTo("Các bước thực hiện:\nBam nut\n\nKết quả mong đợi:\nOK");
    }

    @Test
    void khongCoBuoc_traNull() {
        assertThat(BugSteps.compose("x", null, "y", "z", "w")).isNull();
        assertThat(BugSteps.compose("x", "  ", "y", "z", "w")).isNull();
    }
}
