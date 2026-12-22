package ma.ensa.stageensa.parameters;

import java.math.BigDecimal;

public record GradeThresholds(BigDecimal admission, BigDecimal assezBien, BigDecimal bien, BigDecimal tresBien) {
    public static final GradeThresholds DEFAULTS = new GradeThresholds(
            BigDecimal.TEN, BigDecimal.valueOf(12), BigDecimal.valueOf(14), BigDecimal.valueOf(16));
}
