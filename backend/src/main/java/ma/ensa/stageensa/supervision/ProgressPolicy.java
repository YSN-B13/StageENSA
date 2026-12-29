package ma.ensa.stageensa.supervision;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import ma.ensa.stageensa.common.ConflictException;

public final class ProgressPolicy {
    private ProgressPolicy() {}

    static void submission(LocalDate today, LocalDate start, LocalDate end, int grace) {
        if (today.isBefore(start) || today.isAfter(end.plusDays(grace))) {
            throw new ConflictException("RAPPORT_HORS_PERIODE", "Le rapport doit être déposé pendant la fenêtre de suivi.");
        }
    }

    static LocalDate nextDeadline(LocalDate start, LocalDate end, LocalDate lastReport, int interval) {
        LocalDate reference = lastReport == null || lastReport.isBefore(start) ? start : lastReport;
        LocalDate deadline = reference.plus(interval, ChronoUnit.DAYS);
        return deadline.isAfter(end) ? null : deadline;
    }

    public static boolean overdue(LocalDate today, LocalDate start, LocalDate end, LocalDate lastReport,
            int interval, int grace) {
        var due = nextDeadline(start, end, lastReport, interval);
        return due != null && today.isAfter(due) && !today.isAfter(end.plusDays(grace));
    }
}
