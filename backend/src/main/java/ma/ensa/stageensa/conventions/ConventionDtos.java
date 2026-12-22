package ma.ensa.stageensa.conventions;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

public final class ConventionDtos {
    private ConventionDtos() {}

    public record Details(@NotBlank @Size(max = 255) String sujet, @NotBlank @Size(max = 8000) String missions,
            @NotNull LocalDate dateDebut, @NotNull LocalDate dateFin, boolean gratificationPrevue,
            @Digits(integer = 8, fraction = 2) BigDecimal montantMensuel) {}
    public record Edit(@NotNull @Positive Long tuteurId, @NotNull @Valid Details dossier) {}
    public record Reason(@NotBlank @Size(max = 500) String motif) {}
    public record TutorInput(@NotBlank @Size(max = 80) String nom, @NotBlank @Size(max = 80) String prenom,
            @NotBlank @Email @Size(max = 190) String email, @NotBlank @Size(max = 100) String fonction) {}
    public record Tutor(Long id, String nom, String email, String fonction) {}
    public record Supervisor(Long id, String nom, String departement, long charge, long plafond) {}
    public record SupervisorInput(@NotNull @Positive Long enseignantId) {}

    public record View(Long id, Long candidatureId, String numero, ConventionStatus statut, String etudiant,
            String numeroEtudiant, String filiere, String anneeUniversitaire, String entreprise, String typeOffre,
            Details dossier, Tutor tuteur, Long encadrantId, String encadrant, String motifDecision,
            boolean pdfDisponible, boolean documentSigneDisponible, Instant signeeLe,
            boolean anneeArchivee, Integer periodiciteRapports, Integer delaiRapports,
            LocalDate prochaineEcheanceRapport) {}
}
