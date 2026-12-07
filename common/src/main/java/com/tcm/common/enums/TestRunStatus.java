package com.tcm.common.enums;

/** Trang thai dot kiem thu (SRS 3.6): chi di tien PLANNED -> IN_PROGRESS -> COMPLETED. */
public enum TestRunStatus {
    PLANNED, IN_PROGRESS, COMPLETED;

    /** Trang thai ke tiep hop le (null neu da hoan thanh). */
    public TestRunStatus next() {
        return switch (this) {
            case PLANNED -> IN_PROGRESS;
            case IN_PROGRESS -> COMPLETED;
            case COMPLETED -> null;
        };
    }

    public boolean canTransitionTo(TestRunStatus target) {
        return target != null && target == next();
    }
}
