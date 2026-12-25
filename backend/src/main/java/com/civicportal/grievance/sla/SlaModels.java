package com.civicportal.grievance.sla;

import java.time.*;
import java.util.*;
import jakarta.validation.constraints.*;

public final class SlaModels {
    private SlaModels() {}
    public static final Set<String> PRIORITIES=Set.of("LOW","NORMAL","HIGH","URGENT");
    public record Policy(UUID id,int version,String priority,int responseMinutes,int resolutionMinutes,
                         boolean pauseOnWaiting,int warningPercent,int level2Percent,
                         UUID calendarId,int calendarVersion,String zone,Set<Integer> workingDays,
                         LocalTime opening,LocalTime closing,Set<LocalDate> holidays) {
        public BusinessCalendar calendar() {return new BusinessCalendar(ZoneId.of(zone),workingDays,opening,closing,holidays);}
    }
    public record Context(UUID id,int cycle,String priority,String status,Instant trackingFrom,boolean legacy,int level,String reference) {}
    public record Cycle(UUID complaintId,int cycle,Instant startedAt,String priority,boolean legacy,
                        Instant firstResponseAt,Instant stoppedAt,String stopStatus,Instant responseDueAt,
                        Instant resolutionDueAt,Instant nextCheckAt) {}
    public record Pause(Instant startedAt,Instant endedAt,String reason) {}
    public record Escalation(int level,String trigger,String reason,Instant at) {}
    public record View(int cycle,boolean legacy,Instant startedAt,String priority,int policyVersion,
                       int responseTargetMinutes,int resolutionTargetMinutes,Instant responseDueAt,Instant resolutionDueAt,
                       Instant firstResponseAt,Instant stoppedAt,String responseState,String resolutionState,
                       long responseElapsedSeconds,long resolutionElapsedSeconds,boolean paused,int escalationLevel,
                       String timeZone,List<Pause> pauses,List<Escalation> escalations) {}
    public record Summary(int cycle,Instant responseDueAt,Instant resolutionDueAt,String responseState,String resolutionState,
                          boolean paused,int escalationLevel,boolean legacy) {}
    public record PriorityRequest(@NotNull @PositiveOrZero Long version,@NotBlank String priority,@NotBlank @Size(max=500) String reason) {}
    public record PolicyEdit(@NotNull @Min(1) Integer version,@NotNull @Min(1) @Max(86400) Integer responseMinutes,
                             @NotNull @Min(1) @Max(86400) Integer resolutionMinutes,@NotNull Boolean pauseOnWaiting,
                             @NotNull @Min(1) @Max(99) Integer warningPercent,@NotNull @Min(101) @Max(500) Integer level2Percent) {}
    public record CalendarEdit(@NotNull @Min(1) Integer version,@NotBlank @Size(max=50) String zone,
                               @NotEmpty @Size(max=7) Set<@NotNull @Min(1) @Max(7) Integer> workingDays,
                               @NotNull LocalTime opening,@NotNull LocalTime closing,
                               @NotNull @Size(max=366) Set<@NotNull LocalDate> holidays) {}
    public record CalendarConfig(UUID id,int version,String zone,Set<Integer> workingDays,LocalTime opening,LocalTime closing,Set<LocalDate> holidays) {}
    public record Configuration(List<Policy> policies,CalendarConfig calendar) {}
}
