package com.civicportal.grievance.sla;

import static com.civicportal.grievance.sla.SlaModels.*;
import java.time.Instant;
import java.util.List;

public final class SlaMath {
    private SlaMath() {}
    public static long target(int minutes,int percent) { return ((long)minutes*60*percent+99)/100; }

    /** A pause after the original threshold cannot move that already expired threshold into the future. */
    public static Instant due(BusinessCalendar calendar,Instant start,long target,List<Pause> pauses) {
        Instant anchor=start,deadline=calendar.addSeconds(anchor,target);
        long left=target;
        for(Pause pause:pauses) {
            if(!pause.startedAt().isBefore(deadline)) break;
            Instant begin=pause.startedAt().isBefore(anchor)?anchor:pause.startedAt();
            left=Math.max(0,left-calendar.secondsBetween(anchor,begin));
            if(pause.endedAt()==null) return null;
            anchor=pause.endedAt().isBefore(begin)?begin:pause.endedAt();
            deadline=calendar.addSeconds(anchor,left);
        }
        return deadline;
    }
    public static long elapsed(BusinessCalendar calendar,Instant start,Instant end,List<Pause> pauses){
        long seconds=calendar.secondsBetween(start,end);
        for(Pause p:pauses){
            Instant from=p.startedAt().isBefore(start)?start:p.startedAt();
            Instant to=p.endedAt()==null||p.endedAt().isAfter(end)?end:p.endedAt();
            seconds-=calendar.secondsBetween(from,to);
        }
        return Math.max(0,seconds);
    }
    public static boolean reached(Instant due,Instant now){return due!=null&&!now.isBefore(due);}
}
