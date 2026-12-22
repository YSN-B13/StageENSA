package ma.ensa.stageensa.offers;

import java.time.LocalDate;
import ma.ensa.stageensa.common.BadRequestException;

final class OfferPolicy {
    private OfferPolicy() {}

    static void schedule(InternshipType type, int months, LocalDate start, LocalDate end,
            LocalDate deadline, LocalDate today) {
        if (!type.allows(months) || !start.plusMonths(months).equals(end)) {
            throw new BadRequestException("OFFER_DURATION", "La durée et les dates doivent correspondre aux mois calendaires autorisés pour ce stage.");
        }
        deadline(deadline, start, today);
    }

    static void deadline(LocalDate deadline, LocalDate start, LocalDate today) {
        if (!deadline.isAfter(today) || !deadline.isBefore(start)) {
            throw new BadRequestException("OFFER_DEADLINE", "La date limite doit être après aujourd’hui et avant le début du stage.");
        }
    }
}
