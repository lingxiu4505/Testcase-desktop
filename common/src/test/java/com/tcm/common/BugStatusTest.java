package com.tcm.common;

import com.tcm.common.enums.BugStatus;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class BugStatusTest {

    @Test
    void followsLifecycleFromSrs() {
        assertTrue(BugStatus.NEW.canTransitionTo(BugStatus.ASSIGNED));
        assertTrue(BugStatus.RETEST.canTransitionTo(BugStatus.CLOSED));
        assertTrue(BugStatus.RETEST.canTransitionTo(BugStatus.REOPENED));
        assertTrue(BugStatus.REOPENED.canTransitionTo(BugStatus.IN_PROGRESS));
    }

    @Test
    void rejectsSkippingSteps() {
        assertFalse(BugStatus.NEW.canTransitionTo(BugStatus.FIXED));
        assertFalse(BugStatus.CLOSED.canTransitionTo(BugStatus.REOPENED));
    }
}
