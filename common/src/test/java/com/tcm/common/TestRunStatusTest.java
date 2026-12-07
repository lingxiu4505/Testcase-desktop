package com.tcm.common;

import com.tcm.common.enums.TestRunStatus;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TestRunStatusTest {

    @Test
    void chiDiTienTungBuoc() {
        assertTrue(TestRunStatus.PLANNED.canTransitionTo(TestRunStatus.IN_PROGRESS));
        assertTrue(TestRunStatus.IN_PROGRESS.canTransitionTo(TestRunStatus.COMPLETED));
        assertEquals(TestRunStatus.IN_PROGRESS, TestRunStatus.PLANNED.next());
        assertNull(TestRunStatus.COMPLETED.next());
    }

    @Test
    void khongNhayCocHoacQuayLui() {
        assertFalse(TestRunStatus.PLANNED.canTransitionTo(TestRunStatus.COMPLETED));
        assertFalse(TestRunStatus.COMPLETED.canTransitionTo(TestRunStatus.IN_PROGRESS));
        assertFalse(TestRunStatus.IN_PROGRESS.canTransitionTo(TestRunStatus.IN_PROGRESS));
        assertFalse(TestRunStatus.PLANNED.canTransitionTo(null));
    }
}
