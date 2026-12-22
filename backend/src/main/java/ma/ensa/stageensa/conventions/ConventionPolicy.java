package ma.ensa.stageensa.conventions;

import java.math.BigDecimal;
import java.time.LocalDate;
import ma.ensa.stageensa.common.BadRequestException;
import ma.ensa.stageensa.common.ConflictException;
import ma.ensa.stageensa.offers.Offer;
import ma.ensa.stageensa.referentials.AnneeUniversitaire;

public final class ConventionPolicy {
    private ConventionPolicy() {}

    public static void beforeStart(LocalDate start, LocalDate today) {
        if (!today.isBefore(start)) {
            throw new ConflictException("CONVENTION_STARTED", "La validation ou la signature doit précéder le début du stage.");
        }
    }

    public static void gratification(boolean paid, BigDecimal amount) {
        if (paid && (amount == null || amount.signum() <= 0 || amount.stripTrailingZeros().scale() > 2
                || amount.compareTo(new BigDecimal("99999999.99")) > 0) || !paid && amount != null) {
            throw new BadRequestException("GRATIFICATION_INVALIDE", "Indiquez un montant mensuel positif en dirhams uniquement si une gratification est prévue.");
        }
    }

    static void period(LocalDate start, LocalDate end, Offer offer, AnneeUniversitaire year) {
        boolean valid = start != null && end != null
                && !start.isBefore(year.getDateDebut()) && !start.isAfter(year.getDateFin());
        if (valid) {
            for (int months = 1; months <= 6; months++) {
                if (offer.allowsDuration(months) && start.plusMonths(months).equals(end)) return;
            }
        }
        throw new BadRequestException("PERIODE_INVALIDE", "La période doit correspondre au type de stage et à son année universitaire.");
    }
}
