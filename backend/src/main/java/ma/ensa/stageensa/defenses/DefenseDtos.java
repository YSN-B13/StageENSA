package ma.ensa.stageensa.defenses;

import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

public final class DefenseDtos {
    private DefenseDtos() {}

    public record Schedule(@NotNull @Positive Long conventionId, @NotNull @Positive Long salleId,
            @NotNull Instant dateHeureDebut, @NotNull @Size(min=3,max=3) List<@NotNull @Positive Long> juryIds) {}
    public record RoomInput(@NotBlank @Size(max=30) String code, @NotBlank @Size(max=60) String batiment,
            @Positive int capacite, boolean disponible) {}
    public record Room(Long id, String code, String batiment, int capacite, boolean disponible) {}
    public record Juror(Long enseignantId, String nom, String fonction, BigDecimal note, boolean moi) {}
    public record Report(String fichier, Instant deposeLe, Long soutenanceId) {}
    public record Note(@NotNull BigDecimal note) {}
    public record CorrectionInput(@Positive Long enseignantId, @NotNull BigDecimal nouvelleNoteProposee,
            @NotBlank @Size(max=500) String motif) {}
    public record Correction(Long id, Long enseignantId, int version, BigDecimal notePrecedente,
            BigDecimal noteProposee, String motif, String statut, String motifDecision) {}
    public record Result(int version, BigDecimal moyenneJury, BigDecimal noteTuteur, BigDecimal noteFinale,
            boolean admis, String mention) {}
    public record View(Long id, Long conventionId, String etudiant, Room salle, Instant dateHeureDebut,
            Instant dateHeureFin, boolean archivee, List<Juror> jury, Result resultat, List<Correction> corrections) {}
    public record ListView(List<View> contenu, boolean suivante) {}
}
