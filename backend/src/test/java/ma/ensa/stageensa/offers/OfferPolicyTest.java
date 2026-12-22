package ma.ensa.stageensa.offers;

import java.time.LocalDate;
import ma.ensa.stageensa.common.BadRequestException;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class OfferPolicyTest {
    private final LocalDate today = LocalDate.of(2027, 1, 10);
    private final LocalDate start = LocalDate.of(2027, 2, 1);

    @Test
    void validatesCalendarMonthBoundsAndDuration() {
        assertDoesNotThrow(() -> OfferPolicy.schedule(InternshipType.PFE, 4, start, start.plusMonths(4),
                today.plusDays(1), today));
        assertThrows(BadRequestException.class, () -> OfferPolicy.schedule(InternshipType.PFE, 3, start,
                start.plusMonths(3), today.plusDays(1), today));
        assertThrows(BadRequestException.class, () -> OfferPolicy.schedule(InternshipType.STAGE_ETE, 2, start,
                start.plusMonths(3), today.plusDays(1), today));
    }

    @Test
    void deadlineIsStrictlyAfterTodayAndBeforeStart() {
        assertThrows(BadRequestException.class, () -> OfferPolicy.deadline(today, start, today));
        assertThrows(BadRequestException.class, () -> OfferPolicy.deadline(start, start, today));
        assertDoesNotThrow(() -> OfferPolicy.deadline(start.minusDays(1), start, today));
    }
}
