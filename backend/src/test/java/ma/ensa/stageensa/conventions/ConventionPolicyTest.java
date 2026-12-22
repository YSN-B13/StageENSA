package ma.ensa.stageensa.conventions;

import static org.junit.jupiter.api.Assertions.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import ma.ensa.stageensa.common.BadRequestException;
import ma.ensa.stageensa.common.ConflictException;
import org.junit.jupiter.api.Test;

class ConventionPolicyTest {
    @Test
    void validationAndSignatureMustPrecedeStart() {
        var start = LocalDate.of(2027, 3, 1);
        assertDoesNotThrow(() -> ConventionPolicy.beforeStart(start, start.minusDays(1)));
        assertThrows(ConflictException.class, () -> ConventionPolicy.beforeStart(start, start));
    }

    @Test
    void remunerationRequiresAnExactlyRepresentablePositiveAmount() {
        assertDoesNotThrow(() -> ConventionPolicy.gratification(true, new BigDecimal("25.50")));
        assertThrows(BadRequestException.class, () -> ConventionPolicy.gratification(true, BigDecimal.ZERO));
        assertThrows(BadRequestException.class, () -> ConventionPolicy.gratification(false, BigDecimal.ONE));
        assertThrows(BadRequestException.class, () -> ConventionPolicy.gratification(true, new BigDecimal("0.001")));
    }
}
