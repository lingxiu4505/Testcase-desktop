package com.tcm.desktop.feature.testrun;

import com.tcm.common.dto.TestResultDto;
import com.tcm.common.enums.TestStatus;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/** Tien do 1 dot kiem thu tinh tu ket qua hien tai cua moi Test Case. */
public record RunProgress(int total, Map<TestStatus, Integer> counts) {

    public static RunProgress of(List<TestResultDto> results) {
        Map<TestStatus, Integer> counts = new EnumMap<>(TestStatus.class);
        for (TestStatus s : TestStatus.values()) {
            counts.put(s, 0);
        }
        for (TestResultDto r : results) {
            TestStatus s = r.status() == null ? TestStatus.NOT_RUN : r.status();
            counts.merge(s, 1, Integer::sum);
        }
        return new RunProgress(results.size(), counts);
    }

    public int count(TestStatus status) {
        return counts.getOrDefault(status, 0);
    }

    /** So Test Case da chay (khac Not Run). */
    public int executed() {
        return total - count(TestStatus.NOT_RUN);
    }

    /** Ti le da chay, 0..1. */
    public double ratio() {
        return total == 0 ? 0 : (double) executed() / total;
    }

    /** Ti le Pass tren so da chay, lam tron 1 chu so (%). */
    public double passRate() {
        return executed() == 0 ? 0 : Math.round(count(TestStatus.PASS) * 1000.0 / executed()) / 10.0;
    }

    /** "Da chay 3/5 (60%) - Pass 2, Fail 1, Blocked 0, Not Run 2" */
    public String summary() {
        long percent = Math.round(ratio() * 100);
        return "Da chay " + executed() + "/" + total + " (" + percent + "%) - Pass " + count(TestStatus.PASS)
                + ", Fail " + count(TestStatus.FAIL) + ", Blocked " + count(TestStatus.BLOCKED)
                + ", Not Run " + count(TestStatus.NOT_RUN);
    }
}
