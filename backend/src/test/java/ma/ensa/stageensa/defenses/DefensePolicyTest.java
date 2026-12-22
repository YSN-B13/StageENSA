package ma.ensa.stageensa.defenses;

import static ma.ensa.stageensa.parameters.GradeThresholds.DEFAULTS;

import static org.junit.jupiter.api.Assertions.*;

import java.math.BigDecimal;
import java.util.List;
import ma.ensa.stageensa.common.BadRequestException;
import org.junit.jupiter.api.Test;

class DefensePolicyTest {
    private static BigDecimal n(String value) { return new BigDecimal(value); }

    @Test
    void appliesJuryAndTutorWeightsAndTheMentionBoundaries() {
        var result = DefensePolicy.grade(List.of(n("12"), n("14"), n("16")), n("15"), n(".60"), DEFAULTS);
        assertEquals(n("14.00"), result.juryAverage());
        assertEquals(n("14.40"), result.finalGrade());
        assertEquals("BIEN", result.mention());
        assertEquals("PASSABLE", DefensePolicy.grade(List.of(n("10"), n("10"), n("10")), n("10"), n(".60"), DEFAULTS).mention());
        assertFalse(DefensePolicy.grade(List.of(n("9.99"), n("9.99"), n("9.99")), n("9.99"), n(".60"), DEFAULTS).admitted());
    }

    @Test
    void roundsTheWeightedResultOnlyAfterApplyingTheExactJuryAverage() {
        var result = DefensePolicy.grade(List.of(n("10"), n("10"), n("10.07")), n("10"), n(".60"), DEFAULTS);
        assertEquals(n("10.02"), result.juryAverage());
        assertEquals(n("10.01"), result.finalGrade());
    }

    @Test
    void rejectsMissingJurorsAndGradesOutsideTheScale() {
        assertThrows(BadRequestException.class,
                () -> DefensePolicy.grade(List.of(n("10"), n("10")), n("10"), n(".60"), DEFAULTS));
        assertThrows(BadRequestException.class,
                () -> DefensePolicy.grade(List.of(n("20.01"), n("10"), n("10")), n("10"), n(".60"), DEFAULTS));
    }

}
