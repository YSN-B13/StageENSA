package ma.ensa.stageensa.supervision;

import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

public final class SupervisionDtos {
    private SupervisionDtos() {}

    public record ReportInput(@NotBlank @Size(max = 180) String titre, @Size(max = 2500) String resume) {}
    public record CommentInput(@NotBlank @Size(max = 3000) String contenu) {}
    public record Comment(Long id, Long auteurId, String auteur, String role, Long tuteurId, String contenu, Instant date) {}
    public record Report(Long id, String titre, String resume, String fichier, Instant deposeLe, List<Comment> commentaires) {}
    public record Criteria(Long id, String libelle) {}
    public record CriterionInput(@NotBlank @Size(max = 120) String libelle, boolean actif) {}
    public record EvaluationInput(@NotBlank @Size(max = 3000) String appreciation,
            @NotEmpty @Size(max = 40) Map<@Positive Long, @NotNull BigDecimal> notes) {}
    public record Score(Long critereId, String libelle, BigDecimal note) {}
    public record Evaluation(Long id, Long tuteurId, Long auteurId, String appreciation,
            BigDecimal moyenne, BigDecimal noteFinale, Boolean admis, String mention, Instant date, List<Score> notes) {}
    public record Followup(LocalDate prochaineEcheance, LocalDate depotPossibleJusquAu, boolean retard,
            List<Report> rapports, Evaluation evaluation) {}
}
