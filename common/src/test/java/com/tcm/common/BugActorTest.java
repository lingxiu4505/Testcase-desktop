package com.tcm.common;

import com.tcm.common.enums.BugActor;
import com.tcm.common.enums.BugStatus;
import com.tcm.common.enums.Role;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class BugActorTest {

    @Test
    void developerStepsBelongToAssignee() {
        assertEquals(BugActor.ASSIGNEE, BugActor.forTarget(BugStatus.IN_PROGRESS));
        assertEquals(BugActor.ASSIGNEE, BugActor.forTarget(BugStatus.FIXED));
    }

    @Test
    void testingStepsBelongToQa() {
        assertEquals(BugActor.QA, BugActor.forTarget(BugStatus.ASSIGNED));
        assertEquals(BugActor.QA, BugActor.forTarget(BugStatus.RETEST));
        assertEquals(BugActor.QA, BugActor.forTarget(BugStatus.CLOSED));
        assertEquals(BugActor.QA, BugActor.forTarget(BugStatus.REOPENED));
        assertThrows(IllegalArgumentException.class, () -> BugActor.forTarget(BugStatus.NEW));
    }

    @Test
    void onlyAssignedDeveloperFixes() {
        assertTrue(BugActor.canMoveTo(BugStatus.FIXED, Role.DEVELOPER, true));
        assertFalse(BugActor.canMoveTo(BugStatus.FIXED, Role.DEVELOPER, false));
        assertFalse(BugActor.canMoveTo(BugStatus.IN_PROGRESS, Role.TESTER, false));
        assertFalse(BugActor.canMoveTo(BugStatus.IN_PROGRESS, Role.ADMIN, false));
    }

    @Test
    void developerCannotCloseOrReopen() {
        assertFalse(BugActor.canMoveTo(BugStatus.CLOSED, Role.DEVELOPER, true));
        assertFalse(BugActor.canMoveTo(BugStatus.REOPENED, Role.DEVELOPER, true));
        assertTrue(BugActor.canMoveTo(BugStatus.CLOSED, Role.TESTER, false));
        assertTrue(BugActor.canMoveTo(BugStatus.REOPENED, Role.PROJECT_MANAGER, false));
        assertFalse(BugActor.canMoveTo(BugStatus.NEW, Role.ADMIN, false));
    }

    @Test
    void adminChiXem_khongThamGiaVongDoiBug() {
        for (BugStatus target : new BugStatus[]{BugStatus.ASSIGNED, BugStatus.RETEST, BugStatus.CLOSED,
                BugStatus.REOPENED, BugStatus.IN_PROGRESS, BugStatus.FIXED}) {
            assertFalse(BugActor.canMoveTo(target, Role.ADMIN, false), target.name());
        }
        assertFalse(BugActor.QA.allows(Role.ADMIN, false));
        assertFalse(BugActor.QA.allows(null, false));
        assertTrue(BugActor.QA.allows(Role.TESTER, false));
        assertTrue(BugActor.QA.allows(Role.PROJECT_MANAGER, false));
    }
}
