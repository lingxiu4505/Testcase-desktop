package com.tcm.common.enums;

/** Ky thuat thiet ke kiem thu cho AI (SRS 3.4). */
public enum TestTechnique {
    EQUIVALENCE_PARTITIONING("EP"),
    BOUNDARY_VALUE_ANALYSIS("BVA"),
    DECISION_TABLE("Bảng quyết định"),
    STATE_TRANSITION("Chuyển đổi trạng thái");

    private final String label;

    TestTechnique(String label) {
        this.label = label;
    }

    public String label() {
        return label;
    }
}
