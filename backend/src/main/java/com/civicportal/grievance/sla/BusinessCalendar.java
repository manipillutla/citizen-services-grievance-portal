package com.civicportal.grievance.sla;

import java.time.*;
import java.util.Set;

/** Immutable calendar used by a complaint snapshot; intervals are [opening, closing). */
public record BusinessCalendar(ZoneId zone,Set<Integer> workingDays,LocalTime opening,LocalTime closing,Set<LocalDate> holidays) {
    public BusinessCalendar {
        workingDays=Set.copyOf(workingDays); holidays=Set.copyOf(holidays);
        if(workingDays.isEmpty()||workingDays.stream().anyMatch(n->n<1||n>7)||!closing.isAfter(opening))
            throw new IllegalArgumentException("Invalid business calendar");
    }
    private boolean works(LocalDate day) { return workingDays.contains(day.getDayOfWeek().getValue())&&!holidays.contains(day); }
    private Instant open(LocalDate day) { return day.atTime(opening).atZone(zone).toInstant(); }
    private Instant close(LocalDate day) { return day.atTime(closing).atZone(zone).toInstant(); }
    private static Instant max(Instant a,Instant b) { return a.isAfter(b)?a:b; }
    private static Instant min(Instant a,Instant b) { return a.isBefore(b)?a:b; }

    public long secondsBetween(Instant from,Instant to) {
        if(!to.isAfter(from)) return 0;
        LocalDate day=from.atZone(zone).toLocalDate(),last=to.atZone(zone).toLocalDate();
        long seconds=0;
        while(!day.isAfter(last)) {
            if(works(day)) {
                Instant start=max(from,open(day)),end=min(to,close(day));
                if(end.isAfter(start)) seconds+=Duration.between(start,end).getSeconds();
            }
            day=day.plusDays(1);
        }
        return seconds;
    }
    public Instant addSeconds(Instant from,long seconds) {
        if(seconds<0) throw new IllegalArgumentException("Negative target");
        if(seconds==0) return from;
        LocalDate day=from.atZone(zone).toLocalDate();
        for(;;day=day.plusDays(1)) {
            if(!works(day)) continue;
            Instant start=max(from,open(day)),end=close(day);
            if(!end.isAfter(start)) continue;
            long available=Duration.between(start,end).getSeconds();
            if(seconds<=available) return start.plusSeconds(seconds);
            seconds-=available;
        }
    }
}
