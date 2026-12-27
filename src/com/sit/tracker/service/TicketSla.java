package com.sit.tracker.service;

import com.sit.tracker.model.Ticket;
import com.sit.tracker.model.TicketStatus;

import java.time.Duration;
import java.time.LocalDateTime;

/**
 * Response-time SLA helper: the first response to a fault ticket is due
 * {@code createdAt + urgency.targetResponseHours}. Keeping the formulas in
 * one place means the tickets table, the workbench and the self test all
 * agree on what "overdue" means.
 */
public final class TicketSla {

    private TicketSla() {
    }

    /** When the first response is due for a non-resolved ticket. */
    public static LocalDateTime responseDueAt(Ticket t) {
        return t.getCreatedAt().plusHours(t.getUrgency().getTargetResponseHours());
    }

    /** Short SLA line for tables: "Due in 3h", "Overdue 2h", "Resolved". */
    public static String line(Ticket t) {
        if (t.getStatus() == TicketStatus.RESOLVED) {
            return "Resolved";
        }
        long mins = Duration.between(LocalDateTime.now(), responseDueAt(t)).toMinutes();
        if (mins < 0) {
            return "Overdue " + (-mins / 60) + "h";
        }
        if (mins < 60) {
            return "Due in " + mins + "m";
        }
        return "Due in " + (mins / 60) + "h";
    }
}
