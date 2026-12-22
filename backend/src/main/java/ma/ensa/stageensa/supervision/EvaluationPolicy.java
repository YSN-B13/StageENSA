package ma.ensa.stageensa.supervision;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Collection;
import ma.ensa.stageensa.common.BadRequestException;
import ma.ensa.stageensa.parameters.GradeThresholds;

public final class EvaluationPolicy {
    private EvaluationPolicy() {}

    static BigDecimal average(Collection<BigDecimal> scores) {
        if (scores.isEmpty() || scores.stream().anyMatch(n -> n == null || n.signum() < 0
                || n.compareTo(BigDecimal.valueOf(20)) > 0 || n.stripTrailingZeros().scale() > 2)) {
            throw new BadRequestException("EVALUATION_NOTES", "Chaque note doit être comprise entre 0 et 20, avec deux décimales au plus.");
        }
        return scores.stream().reduce(BigDecimal.ZERO, BigDecimal::add)
                .divide(BigDecimal.valueOf(scores.size()), 2, RoundingMode.HALF_UP);
    }

    public static String mention(BigDecimal grade, GradeThresholds thresholds) {
        if (grade.compareTo(thresholds.admission()) < 0) return null;
        if (grade.compareTo(thresholds.tresBien()) >= 0) return "TRES_BIEN";
        if (grade.compareTo(thresholds.bien()) >= 0) return "BIEN";
        if (grade.compareTo(thresholds.assezBien()) >= 0) return "ASSEZ_BIEN";
        return "PASSABLE";
    }
}
