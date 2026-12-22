package ma.ensa.stageensa.defenses;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import ma.ensa.stageensa.common.BadRequestException;
import ma.ensa.stageensa.parameters.GradeThresholds;
import ma.ensa.stageensa.supervision.EvaluationPolicy;

final class DefensePolicy {
    private static final BigDecimal THREE = BigDecimal.valueOf(3);

    private DefensePolicy() {}

    static void validateNote(BigDecimal note) {
        if (note == null || note.signum() < 0 || note.compareTo(BigDecimal.valueOf(20)) > 0
                || note.stripTrailingZeros().scale() > 2) {
            throw new BadRequestException("JURY_NOTE", "Saisissez une note entre 0 et 20, avec deux décimales au plus.");
        }
    }

    static Result grade(List<BigDecimal> jury, BigDecimal tutor, BigDecimal juryWeight, GradeThresholds thresholds) {
        if (jury.size() != 3) throw new BadRequestException("JURY_NOTES", "Trois notes de jury sont requises.");
        jury.forEach(DefensePolicy::validateNote);
        validateNote(tutor);
        var jurySum = jury.stream().reduce(BigDecimal.ZERO, BigDecimal::add);
        var tutorWeight = BigDecimal.ONE.subtract(juryWeight);
        var weightedSum = jurySum.multiply(juryWeight).add(tutor.multiply(tutorWeight).multiply(THREE));
        var grade = weightedSum.divide(THREE, 2, RoundingMode.HALF_UP);
        var mention = EvaluationPolicy.mention(grade, thresholds);
        return new Result(jurySum.divide(THREE, 2, RoundingMode.HALF_UP), grade, mention != null, mention);
    }

    record Result(BigDecimal juryAverage, BigDecimal finalGrade, boolean admitted, String mention) {}
}
