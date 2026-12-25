package com.civicportal.grievance.sla;

import org.junit.jupiter.api.Test;
import java.time.*;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;
import static com.civicportal.grievance.sla.SlaModels.Pause;

class BusinessCalendarTest {
    private final ZoneId zone=ZoneId.of("Asia/Kolkata");
    private final BusinessCalendar calendar=new BusinessCalendar(zone,Set.of(1,2,3,4,5), LocalTime.of(9,30),LocalTime.of(17,30),Set.of(LocalDate.of(2026,12,28)));
    private Instant at(String dateTime){return LocalDateTime.parse(dateTime).atZone(zone).toInstant();}
    @Test void skipsWeekendHolidayAndClosedHours(){
        Instant from=at("2026-12-25T16:30"), due=at("2026-12-29T10:30");
        assertEquals(due,calendar.addSeconds(from,7200));
        assertEquals(7200,calendar.secondsBetween(from,due));
        assertEquals(at("2026-12-29T10:30"),calendar.addSeconds(at("2026-12-26T12:00"),3600));
    }
    @Test void pausesExtendResolutionButNotResponse(){
        Instant start=at("2026-12-24T09:30"),begin=at("2026-12-24T10:30"),end=at("2026-12-24T12:30");
        assertEquals(at("2026-12-24T13:30"),SlaMath.due(calendar,start,7200,List.of(new Pause(begin,end,"waiting"))));
        assertNull(SlaMath.due(calendar,start,7200,List.of(new Pause(begin,null,"waiting"))));
        assertEquals(3600,SlaMath.elapsed(calendar,start,end,List.of(new Pause(begin,null,"waiting"))));
        assertEquals(10800,SlaMath.elapsed(calendar,start,end,List.of()));
        assertEquals(at("2026-12-24T11:30"),SlaMath.due(calendar,start,7200,List.of()));
    }
    @Test void alreadyBreachedDeadlineCannotBeUnbreachedByPause(){
        Instant start=at("2026-12-24T09:30"),deadline=at("2026-12-24T11:30"),pause=at("2026-12-24T12:30");
        assertEquals(deadline,SlaMath.due(calendar,start,7200,List.of(new Pause(pause,null,"waiting"))));
        assertTrue(SlaMath.reached(deadline,deadline));
        assertFalse(SlaMath.reached(deadline,deadline.minusSeconds(1)));
        assertEquals(11520,SlaMath.target(240,80));
        assertEquals(21600,SlaMath.target(240,150));
    }
}
