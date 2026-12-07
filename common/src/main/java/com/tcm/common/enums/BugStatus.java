package com.tcm.common.enums;

import java.util.EnumSet;
import java.util.Map;
import java.util.Set;

/**
 * Vong doi loi (SRS 3.7):
 * New -> Assigned -> In Progress -> Fixed -> Retest -> (Pass) Closed | (Fail) Reopened -> In Progress
 */
public enum BugStatus {
    NEW, ASSIGNED, IN_PROGRESS, FIXED, RETEST, CLOSED, REOPENED;

    private static final Map<BugStatus, Set<BugStatus>> TRANSITIONS = Map.of(
            NEW, EnumSet.of(ASSIGNED),
            ASSIGNED, EnumSet.of(IN_PROGRESS),
            IN_PROGRESS, EnumSet.of(FIXED),
            FIXED, EnumSet.of(RETEST),
            RETEST, EnumSet.of(CLOSED, REOPENED),
            REOPENED, EnumSet.of(IN_PROGRESS),
            CLOSED, EnumSet.noneOf(BugStatus.class)
    );

    public Set<BugStatus> nextStatuses() {
        return TRANSITIONS.get(this);
    }

    public boolean canTransitionTo(BugStatus target) {
        return nextStatuses().contains(target);
    }
}
