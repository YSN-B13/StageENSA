package ma.ensa.stageensa.common;

import java.time.Instant;
import java.util.List;

/**
 * Format standardisé des erreurs REST JSON (sans stack trace ni secret).
 */
public record ApiErrorResponse(
        Instant timestamp,
        int status,
        String code,
        String message,
        String path,
        List<FieldErrorItem> fieldErrors
) {
    public record FieldErrorItem(String field, String message) {}
}
