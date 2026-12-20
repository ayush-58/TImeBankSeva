package com.timebankseva;

import com.timebankseva.model.*;
import com.timebankseva.service.DefaultMatchScoringStrategy;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class TimeBankDomainTests {

    @Test
    void testPolymorphicMemberFactoryAndVerificationRules() {
        CommunityMember senior = MemberFactory.create("SENIOR");
        CommunityMember student = MemberFactory.create("STUDENT");
        CommunityMember coordinator = MemberFactory.create("COORDINATOR");

        assertInstanceOf(SeniorMember.class, senior);
        assertInstanceOf(StudentMember.class, student);
        assertInstanceOf(CoordinatorMember.class, coordinator);

        assertFalse(student.canVerifyMembers());
        assertTrue(coordinator.canVerifyMembers());
        assertTrue(coordinator.canManageCommunityPool());

        student.setId(10L);
        student.setVerified(false);

        HelpRequest errands = new HelpRequest();
        errands.setRequesterId(1L);
        errands.setCategory("ERRANDS");
        assertFalse(student.canAcceptRequest(errands));

        student.setVerified(true);
        assertTrue(student.canAcceptRequest(errands));
    }

    @Test
    void testCategoryDurationCaps() {
        assertEquals(2.0, RequestCategory.DIGITAL_HELP.getMaxDurationHours());
        assertEquals(4.0, RequestCategory.TUTORING.getMaxDurationHours());
        assertTrue(RequestCategory.ERRANDS.requiresVerifiedVolunteer());
        assertFalse(RequestCategory.DIGITAL_HELP.requiresVerifiedVolunteer());
    }

    @Test
    void testMatchScoringStrategy() {
        StudentMember student = new StudentMember(2L, "Aarav", "a@b.com", "Indiranagar", "", true, "");
        student.setSkills(List.of(new Skill(1L, "UPI Basics", "DIGITAL_HELP", "EXPERT")));

        HelpRequest req = new HelpRequest();
        req.setArea("Indiranagar");
        req.setCategory("DIGITAL_HELP");
        req.setScheduledDate(LocalDate.now().plusDays(1));
        req.setDurationHours(new BigDecimal("1.00"));

        DefaultMatchScoringStrategy strategy = new DefaultMatchScoringStrategy();
        int score = strategy.scoreMatch(student, req, LocalDate.now().plusDays(1));
        assertEquals(100, score);
    }

    @Test
    void testInterfacesStaticCounterAndGenericResult() {
        int before = CommunityMember.getMemberObjectsCreated();
        SeniorMember senior = new SeniorMember(5L, "Meera", "m@t.local", "Indiranagar", "", true, "");
        assertTrue(CommunityMember.getMemberObjectsCreated() > before);
        assertEquals("Verified Member", senior.getVerificationBadge());
        assertTrue(senior.getMemberCardSummary().contains("Senior Mentor"));

        HelpRequest req = new HelpRequest();
        req.setDurationHours(new BigDecimal("1.50"));
        assertEquals("1.5 Time Credit(s)", req.describeCreditValue());

        com.timebankseva.util.Result<String> ok = com.timebankseva.util.Result.ok("done", "OK");
        assertTrue(ok.isSuccess());
        assertEquals("done", ok.getData());
        assertEquals("TimeBank Seva", com.timebankseva.util.AppConstants.APP_NAME);
    }
}
